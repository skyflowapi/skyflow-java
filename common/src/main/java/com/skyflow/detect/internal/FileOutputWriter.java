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
import java.nio.file.AccessDeniedException;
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
import java.util.regex.Pattern;

/**
 * Writes the base64 outputs of a successful file run next to, or into a chosen directory for, the
 * local file that was submitted. Internal to the SDK.
 *
 * <p>Each output becomes {@code processed-<input name>.<extension>}. Entity outputs carry their
 * type in the name so they never collide with a processed file of the same extension: ENTITIES
 * becomes {@code processed-entities-<input name>.json} and OBJECT_ENTITIES becomes
 * {@code processed-object-entities-<input name>.json}. If two outputs would still share a name
 * the file type is added before the extension. Files are written only inside the output directory
 * and symbolic links are never followed. Presigned-URL outputs are not fetched and nothing is
 * written for them.
 */
public final class FileOutputWriter {
    private static final String ENTITIES_TYPE = "ENTITIES";
    private static final Pattern SAFE_TYPE = Pattern.compile("[A-Za-z0-9_-]+");
    private static final Set<OpenOption> WRITE_OPTIONS = Collections.unmodifiableSet(new HashSet<OpenOption>(
            Arrays.asList(LinkOption.NOFOLLOW_LINKS, StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)));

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
        if (!hasContent(outputs)) {
            return written;
        }
        return writeOutputs(outputs, stripExtension(inputFileName), directory);
    }

    /** Writes the outputs with content into {@code directory}, or the working directory when it is null. */
    static List<File> writeOutputs(List<FileOutput> outputs, String base, File directory) throws SkyflowException {
        List<File> written = new ArrayList<>();
        File rootFile = directory == null ? new File(".") : directory;
        Set<String> used = new HashSet<>();
        try {
            Path root = rootFile.getAbsoluteFile().toPath().toRealPath();
            try (DirectoryStream<Path> stream = openDirectory(root)) {
                for (FileOutput output : outputs) {
                    if (output == null || output.getProcessedFile() == null) {
                        continue;
                    }
                    String name = fileName(base, output, used);
                    File target = directory == null ? new File(name) : new File(directory, name);
                    if (!isSingleComponent(name)) {
                        throw writeFailure(ErrorLogs.OUTPUT_PATH_OUTSIDE_DIRECTORY,
                                BaseErrorMessage.OutputPathOutsideDirectory, target.getPath(), null);
                    }
                    try {
                        byte[] bytes = Base64.getDecoder().decode(output.getProcessedFile());
                        writeFile(stream, root, name, bytes);
                    } catch (IllegalArgumentException | IOException e) {
                        throw writeFailure(ErrorLogs.OUTPUT_FILE_NOT_WRITTEN,
                                BaseErrorMessage.FailedToWriteOutputFile, target.getPath(), e);
                    }
                    LogUtil.printInfoLog(BaseUtils.parameterizedString(InfoLogs.OUTPUT_FILE_WRITTEN.getLog(),
                            target.getPath()));
                    written.add(target);
                }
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
        String type = safeType(output.getProcessedFileType());
        boolean entities = type.toUpperCase(Locale.ROOT).contains(ENTITIES_TYPE);
        String extension;
        if (output.getProcessedFileExtension() != null) {
            extension = output.getProcessedFileExtension().name().toLowerCase(Locale.ROOT);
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

    /** @return the trimmed type if it is safe to use in a file name, otherwise an empty string */
    static String safeType(String processedFileType) {
        if (processedFileType == null) {
            return "";
        }
        String type = processedFileType.trim();
        return SAFE_TYPE.matcher(type).matches() ? type : "";
    }

    private static boolean hasContent(List<FileOutput> outputs) {
        for (FileOutput output : outputs) {
            if (output != null && output.getProcessedFile() != null) {
                return true;
            }
        }
        return false;
    }

    /** @return the open directory, or null when it can be written but not listed */
    static DirectoryStream<Path> openDirectory(Path root) throws IOException {
        try {
            return Files.newDirectoryStream(root);
        } catch (AccessDeniedException e) {
            return null;
        }
    }

    /** Writes {@code bytes} to {@code name} in {@code root} without following symbolic links. */
    static void writeFile(DirectoryStream<Path> directory, Path root, String name, byte[] bytes)
            throws IOException {
        if (!(directory instanceof SecureDirectoryStream)) {
            Files.write(root.resolve(name), bytes, WRITE_OPTIONS.toArray(new OpenOption[0]));
            return;
        }
        SecureDirectoryStream<Path> secure = (SecureDirectoryStream<Path>) directory;
        try (SeekableByteChannel channel = secure.newByteChannel(root.getFileSystem().getPath(name),
                WRITE_OPTIONS)) {
            ByteBuffer buffer = ByteBuffer.wrap(bytes);
            while (buffer.hasRemaining()) {
                channel.write(buffer);
            }
        }
    }

    static boolean isSingleComponent(String name) {
        return isSingleComponent(name, File.separatorChar);
    }

    /** A backslash separates paths only on Windows; elsewhere it is an ordinary file name character. */
    static boolean isSingleComponent(String name, char separator) {
        return name != null && !name.isEmpty() && name.indexOf('/') < 0
                && (separator != '\\' || name.indexOf('\\') < 0)
                && name.indexOf('\0') < 0 && !".".equals(name) && !"..".equals(name);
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
