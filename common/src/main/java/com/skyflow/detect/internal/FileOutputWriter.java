package com.skyflow.detect.internal;

import com.skyflow.detect.DeidentifyFileSource;
import com.skyflow.detect.FileOutput;
import com.skyflow.errors.BaseErrorMessage;
import com.skyflow.errors.SkyflowException;
import com.skyflow.logs.ErrorLogs;
import com.skyflow.logs.InfoLogs;
import com.skyflow.utils.BaseConstants;
import com.skyflow.utils.BaseUtils;
import com.skyflow.utils.logger.LogUtil;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SeekableByteChannel;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.SecureDirectoryStream;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Writes the base64 outputs of a successful file run next to, or into a chosen directory for, the
 * local file that was submitted. Internal to the SDK.
 *
 * <p>Each output becomes {@code processed-<input name>.<extension>}. Entity outputs carry their
 * type in the name so they never collide with a processed file of the same extension: ENTITIES
 * becomes {@code processed-entities-<input name>.json} and OBJECT_ENTITIES becomes
 * {@code processed-object-entities-<input name>.json}. If two outputs would still share a name
 * the file type is added before the extension. Only file types the Detect API defines are used in
 * a name; any other type is ignored for naming.
 *
 * <p>Every output name must be a single path component: a name that holds a path separator, or
 * that would resolve outside the output directory, is never written. The output directory is
 * resolved to its real path once, and every file is created relative to that directory (through a
 * {@link SecureDirectoryStream} where the platform offers one), so a symbolic link placed inside
 * the directory, or a directory swapped after the check, cannot redirect a write. A symbolic link
 * at an output name is never followed. Presigned-URL outputs are not fetched and nothing is
 * written for them.
 */
public final class FileOutputWriter {
    private static final Set<String> ENTITY_TYPES = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "ENTITIES", "OBJECT_ENTITIES")));
    /** Processed file types the Detect API defines. Only these may appear in an output file name. */
    private static final Set<OpenOption> WRITE_OPTIONS = Collections.unmodifiableSet(new HashSet<OpenOption>(
            Arrays.asList(LinkOption.NOFOLLOW_LINKS, StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)));
    private static final Set<String> KNOWN_TYPES = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "ENTITIES", "OBJECT_ENTITIES", "REDACTED_FILE", "REIDENTIFIED_FILE", "REDACTED_TEXT",
            "REDACTED_TRANSCRIPTION", "REDACTED_DEEPGRAM_TRANSCRIPTION_DIARIZE_JSON", "NONE")));

    private FileOutputWriter() {
    }

    /**
     * @return the files written, in output order; empty when the output type is not BASE64
     * @throws SkyflowException if the directory cannot be created or a file cannot be decoded or written
     */
    public static List<File> write(List<FileOutput> outputs, DeidentifyFileSource outputType, String inputFileName,
                                   String outputDirectory) throws SkyflowException {
        List<File> written = new ArrayList<>();
        if (outputs == null || outputs.isEmpty()) {
            return written;
        }
        if (outputType == null || !"BASE64".equals(outputType.name())) {
            LogUtil.printInfoLog(BaseUtils.parameterizedString(InfoLogs.OUTPUT_NOT_WRITTEN_FOR_OUTPUT_TYPE.getLog(),
                    String.valueOf(outputType)));
            return written;
        }
        File directory = outputDirectory == null || outputDirectory.trim().isEmpty() ? null : new File(outputDirectory);
        if (directory != null && !directory.isDirectory() && !directory.mkdirs()) {
            throw writeFailure(ErrorLogs.OUTPUT_DIRECTORY_NOT_CREATED, BaseErrorMessage.FailedToWriteOutputFile,
                    directory.getPath(), null);
        }
        File rootFile = directory == null ? new File(".") : directory;
        Path root;
        try {
            // Resolve the chosen directory once; every write below is made relative to this real path.
            root = rootFile.getAbsoluteFile().toPath().toRealPath();
        } catch (IOException e) {
            throw writeFailure(ErrorLogs.OUTPUT_DIRECTORY_NOT_CREATED, BaseErrorMessage.FailedToWriteOutputFile,
                    rootFile.getPath(), e);
        }
        String base = stripExtension(inputFileName);
        Set<String> used = new HashSet<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(root)) {
            SecureDirectoryStream<Path> secure = stream instanceof SecureDirectoryStream
                    ? (SecureDirectoryStream<Path>) stream : null;
            for (FileOutput output : outputs) {
                if (output == null || output.getProcessedFile() == null) {
                    continue;
                }
                String name = fileName(base, output, used);
                File target = directory == null ? new File(name) : new File(directory, name);
                if (!isSingleComponent(name) || !isInside(root, root.resolve(name).toFile())) {
                    throw writeFailure(ErrorLogs.OUTPUT_PATH_OUTSIDE_DIRECTORY,
                            BaseErrorMessage.OutputPathOutsideDirectory, target.getPath(), null);
                }
                try {
                    byte[] bytes = Base64.getDecoder().decode(output.getProcessedFile());
                    writeFile(secure, root, name, bytes);
                } catch (IllegalArgumentException | IOException e) {
                    throw writeFailure(ErrorLogs.OUTPUT_FILE_NOT_WRITTEN, BaseErrorMessage.FailedToWriteOutputFile,
                            target.getPath(), e);
                }
                LogUtil.printInfoLog(BaseUtils.parameterizedString(InfoLogs.OUTPUT_FILE_WRITTEN.getLog(),
                        target.getPath()));
                written.add(target);
            }
        } catch (IOException e) {
            throw writeFailure(ErrorLogs.OUTPUT_DIRECTORY_NOT_CREATED, BaseErrorMessage.FailedToWriteOutputFile,
                    rootFile.getPath(), e);
        }
        return written;
    }

    /**
     * @param base the input file name without its extension
     * @return {@code processed-<base>.<ext>}, or {@code processed-<type>-<base>.json} for entity outputs
     */
    static String fileName(String base, FileOutput output, Set<String> used) {
        String type = knownType(output.getProcessedFileType());
        boolean entities = ENTITY_TYPES.contains(type);
        String extension;
        if (output.getProcessedFileExtension() != null) {
            extension = output.getProcessedFileExtension().name().toLowerCase();
        } else if (entities) {
            extension = "json";
        } else {
            extension = "bin";
        }
        // ENTITIES -> processed-entities-<base>, OBJECT_ENTITIES -> processed-object-entities-<base>
        String stem = entities
                ? BaseConstants.PROCESSED_FILE_NAME_PREFIX + type.toLowerCase(Locale.ROOT).replace('_', '-') + "-" + base
                : BaseConstants.PROCESSED_FILE_NAME_PREFIX + base;
        String name = stem + "." + extension;
        if (!used.add(name)) {
            name = stem + "." + (type.isEmpty() ? String.valueOf(used.size()) : type.toLowerCase(Locale.ROOT)) + "." + extension;
            used.add(name);
        }
        return name;
    }

    /**
     * @return the type in upper case if the Detect API defines it, otherwise an empty string
     */
    static String knownType(String processedFileType) {
        if (processedFileType == null) {
            return "";
        }
        String type = processedFileType.trim().toUpperCase(Locale.ROOT);
        return KNOWN_TYPES.contains(type) ? type : "";
    }

    /**
     * Creates or truncates {@code name} in {@code root} and writes {@code bytes} to it, never
     * following a symbolic link at {@code name}. With a {@link SecureDirectoryStream} the file is
     * opened relative to the already-open directory, so the directory cannot be swapped underneath.
     */
    private static void writeFile(SecureDirectoryStream<Path> secure, Path root, String name, byte[] bytes)
            throws IOException {
        if (secure == null) {
            Files.write(root.resolve(name), bytes, WRITE_OPTIONS.toArray(new OpenOption[0]));
            return;
        }
        try (SeekableByteChannel channel = secure.newByteChannel(root.getFileSystem().getPath(name),
                WRITE_OPTIONS)) {
            ByteBuffer buffer = ByteBuffer.wrap(bytes);
            while (buffer.hasRemaining()) {
                channel.write(buffer);
            }
        }
    }

    /**
     * @return true if {@code name} is one path component: no separator of any platform, not empty,
     *         and not {@code .} or {@code ..}
     */
    static boolean isSingleComponent(String name) {
        return name != null && !name.isEmpty() && name.indexOf('/') < 0 && name.indexOf('\\') < 0
                && name.indexOf('\0') < 0 && !".".equals(name) && !"..".equals(name);
    }

    /**
     * @return true if {@code target} resolves to a path strictly inside {@code root}
     */
    static boolean isInside(Path root, File target) {
        Path resolved = target.getAbsoluteFile().toPath().normalize();
        return !resolved.equals(root) && resolved.startsWith(root);
    }

    static String stripExtension(String fileName) {
        if (fileName == null || fileName.isEmpty()) {
            return "output";
        }
        int dot = fileName.lastIndexOf('.');
        return dot > 0 ? fileName.substring(0, dot) : fileName;
    }

    private static SkyflowException writeFailure(ErrorLogs log, BaseErrorMessage error, String path,
                                                 Exception cause) {
        LogUtil.printErrorLog(BaseUtils.parameterizedString(log.getLog(), path));
        String message = BaseUtils.parameterizedString(error.getMessage(), path);
        return cause == null ? new SkyflowException(message) : new SkyflowException(message, cause);
    }
}
