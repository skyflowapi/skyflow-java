package com.skyflow.detect.internal;

import com.skyflow.detect.TestDeidentifySource;
import com.skyflow.detect.DeidentifyFileDataFormat;
import com.skyflow.detect.FileOutput;
import com.skyflow.errors.SkyflowException;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.List;

public class FileOutputWriterTests {

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    private static String b64(String text) {
        return Base64.getEncoder().encodeToString(text.getBytes());
    }

    @Test
    public void writesEachOutputWithV1StyleNames() throws Exception {
        List<File> written = FileOutputWriter.write(Arrays.asList(
                new FileOutput(b64("%PDF"), "REDACTED_FILE", DeidentifyFileDataFormat.PDF),
                new FileOutput(b64("[]"), "ENTITIES", null)),
                TestDeidentifySource.BASE64, "invoice.pdf", folder.getRoot().getPath());

        Assert.assertEquals(2, written.size());
        Assert.assertEquals("processed-invoice.pdf", written.get(0).getName());
        Assert.assertEquals("processed-entities-invoice.json", written.get(1).getName());
        Assert.assertEquals("%PDF", new String(Files.readAllBytes(written.get(0).toPath())));
        Assert.assertEquals("[]", new String(Files.readAllBytes(written.get(1).toPath())));
        Assert.assertEquals(folder.getRoot(), written.get(0).getParentFile());
    }

    @Test
    public void stripExtensionFallsBackToOutputForMissingNames() {
        Assert.assertEquals("output", FileOutputWriter.stripExtension(null));
        Assert.assertEquals("output", FileOutputWriter.stripExtension(""));
        Assert.assertEquals("invoice", FileOutputWriter.stripExtension("invoice.pdf"));
        Assert.assertEquals("archive.tar", FileOutputWriter.stripExtension("archive.tar.gz"));
        Assert.assertEquals("README", FileOutputWriter.stripExtension("README"));
        Assert.assertEquals(".hidden", FileOutputWriter.stripExtension(".hidden"));
    }

    @Test
    public void nestedOutputDirectoryIsCreatedOnDemand() throws Exception {
        File nested = new File(folder.getRoot(), "a/b/c");
        Assert.assertFalse(nested.exists());
        List<File> written = FileOutputWriter.write(
                Collections.singletonList(new FileOutput(b64("x"), "REDACTED_FILE", DeidentifyFileDataFormat.TXT)),
                TestDeidentifySource.BASE64, "n.txt", nested.getPath());
        Assert.assertEquals(1, written.size());
        Assert.assertEquals(nested, written.get(0).getParentFile());
        Assert.assertEquals("processed-n.txt", written.get(0).getName());
    }

    @Test
    public void entityOutputsCarryTheirTypeInTheName() throws Exception {
        List<File> written = FileOutputWriter.write(Arrays.asList(
                new FileOutput(b64("a"), "ENTITIES", DeidentifyFileDataFormat.JSON),
                new FileOutput(b64("b"), "OBJECT_ENTITIES", DeidentifyFileDataFormat.JSON)),
                TestDeidentifySource.BASE64, "scan.png", folder.getRoot().getPath());
        Assert.assertEquals("processed-entities-scan.json", written.get(0).getName());
        Assert.assertEquals("processed-object-entities-scan.json", written.get(1).getName());
    }

    @Test
    public void jsonInputDoesNotCollideWithItsEntitiesOutput() throws Exception {
        List<File> written = FileOutputWriter.write(Arrays.asList(
                new FileOutput(b64("{}"), "REDACTED_TEXT", DeidentifyFileDataFormat.JSON),
                new FileOutput(b64("[]"), "ENTITIES", DeidentifyFileDataFormat.JSON)),
                TestDeidentifySource.BASE64, "data.json", folder.getRoot().getPath());
        Assert.assertEquals("processed-data.json", written.get(0).getName());
        Assert.assertEquals("processed-entities-data.json", written.get(1).getName());
    }

    @Test
    public void nameCollisionsGetTheFileTypeInserted() throws Exception {
        List<File> written = FileOutputWriter.write(Arrays.asList(
                new FileOutput(b64("a"), "REDACTED_FILE", DeidentifyFileDataFormat.TXT),
                new FileOutput(b64("b"), "REDACTED_TEXT", DeidentifyFileDataFormat.TXT)),
                TestDeidentifySource.BASE64, "notes.txt", folder.getRoot().getPath());
        Assert.assertEquals("processed-notes.txt", written.get(0).getName());
        Assert.assertEquals("processed-notes.redacted_text.txt", written.get(1).getName());
    }

    @Test
    public void createsMissingOutputDirectory() throws Exception {
        File nested = new File(folder.getRoot(), "a/b/c");
        List<File> written = FileOutputWriter.write(
                Collections.singletonList(new FileOutput(b64("x"), "REDACTED_TEXT", DeidentifyFileDataFormat.TXT)),
                TestDeidentifySource.BASE64, "notes.txt", nested.getPath());
        Assert.assertTrue(nested.isDirectory());
        Assert.assertEquals(new File(nested, "processed-notes.txt"), written.get(0));
    }

    @Test
    public void presignedUrlOutputsAreNotWritten() throws Exception {
        List<File> written = FileOutputWriter.write(
                Collections.singletonList(new FileOutput("https://s3/out", "REDACTED_FILE", DeidentifyFileDataFormat.PDF)),
                TestDeidentifySource.PRESIGNED_URL, "invoice.pdf", folder.getRoot().getPath());
        Assert.assertTrue(written.isEmpty());
        Assert.assertEquals(0, folder.getRoot().list().length);
    }

    @Test
    public void emptyOrNullOutputsWriteNothing() throws Exception {
        Assert.assertTrue(FileOutputWriter.write(null, TestDeidentifySource.BASE64, "x.txt", folder.getRoot().getPath()).isEmpty());
        Assert.assertTrue(FileOutputWriter.write(Collections.emptyList(), TestDeidentifySource.BASE64, "x.txt", folder.getRoot().getPath()).isEmpty());
        Assert.assertTrue(FileOutputWriter.write(Collections.singletonList(new FileOutput(null, "ENTITIES", null)),
                TestDeidentifySource.BASE64, "x.txt", folder.getRoot().getPath()).isEmpty());
    }

    @Test
    public void invalidBase64IsReportedAsWriteFailure() {
        try {
            FileOutputWriter.write(Collections.singletonList(new FileOutput("not base64!", "REDACTED_FILE", DeidentifyFileDataFormat.TXT)),
                    TestDeidentifySource.BASE64, "x.txt", folder.getRoot().getPath());
            Assert.fail("expected SkyflowException");
        } catch (SkyflowException e) {
            Assert.assertTrue(e.getMessage(), e.getMessage().contains("processed-x.txt"));
        }
    }

    // ---- naming branches -------------------------------------------------------------------

    @Test
    public void nullOrEmptyTypeFallsBackToPlainName() throws Exception {
        List<File> written = FileOutputWriter.write(Arrays.asList(
                new FileOutput(b64("a"), null, DeidentifyFileDataFormat.PDF),
                new FileOutput(b64("b"), "", DeidentifyFileDataFormat.TXT)),
                TestDeidentifySource.BASE64, "invoice.pdf", folder.getRoot().getPath());
        Assert.assertEquals("processed-invoice.pdf", written.get(0).getName());
        Assert.assertEquals("processed-invoice.txt", written.get(1).getName());
    }

    @Test
    public void nonEntityOutputWithoutExtensionGetsBin() throws Exception {
        List<File> written = FileOutputWriter.write(
                Collections.singletonList(new FileOutput(b64("x"), "REDACTED_TRANSCRIPTION", null)),
                TestDeidentifySource.BASE64, "call.mp3", folder.getRoot().getPath());
        Assert.assertEquals("processed-call.bin", written.get(0).getName());
    }

    @Test
    public void entityOutputHonoursAnExplicitExtension() throws Exception {
        List<File> written = FileOutputWriter.write(
                Collections.singletonList(new FileOutput(b64("x"), "ENTITIES", DeidentifyFileDataFormat.TXT)),
                TestDeidentifySource.BASE64, "notes.txt", folder.getRoot().getPath());
        Assert.assertEquals("processed-entities-notes.txt", written.get(0).getName());
    }

    @Test
    public void entityTypeMatchIsCaseInsensitive() throws Exception {
        List<File> written = FileOutputWriter.write(
                Collections.singletonList(new FileOutput(b64("x"), "entities", null)),
                TestDeidentifySource.BASE64, "notes.txt", folder.getRoot().getPath());
        Assert.assertEquals("processed-entities-notes.json", written.get(0).getName());
    }

    @Test
    public void duplicateEntityOutputsGetTheTypeInsertedOnCollision() throws Exception {
        List<File> written = FileOutputWriter.write(Arrays.asList(
                new FileOutput(b64("a"), "ENTITIES", DeidentifyFileDataFormat.JSON),
                new FileOutput(b64("b"), "ENTITIES", DeidentifyFileDataFormat.JSON)),
                TestDeidentifySource.BASE64, "scan.png", folder.getRoot().getPath());
        Assert.assertEquals("processed-entities-scan.json", written.get(0).getName());
        Assert.assertEquals("processed-entities-scan.entities.json", written.get(1).getName());
    }

    @Test
    public void collisionWithoutATypeUsesARunningNumber() throws Exception {
        List<File> written = FileOutputWriter.write(Arrays.asList(
                new FileOutput(b64("a"), null, DeidentifyFileDataFormat.TXT),
                new FileOutput(b64("b"), null, DeidentifyFileDataFormat.TXT),
                new FileOutput(b64("c"), null, DeidentifyFileDataFormat.TXT)),
                TestDeidentifySource.BASE64, "notes.txt", folder.getRoot().getPath());
        Assert.assertEquals("processed-notes.txt", written.get(0).getName());
        Assert.assertEquals("processed-notes.1.txt", written.get(1).getName());
        Assert.assertEquals("processed-notes.2.txt", written.get(2).getName());
    }

    @Test
    public void inputNamesWithoutAnExtensionOrWithLeadingDotAreKept() throws Exception {
        List<File> plain = FileOutputWriter.write(
                Collections.singletonList(new FileOutput(b64("x"), "ENTITIES", null)),
                TestDeidentifySource.BASE64, "README", folder.getRoot().getPath());
        Assert.assertEquals("processed-entities-README.json", plain.get(0).getName());

        List<File> dotted = FileOutputWriter.write(
                Collections.singletonList(new FileOutput(b64("x"), "REDACTED_TEXT", DeidentifyFileDataFormat.TXT)),
                TestDeidentifySource.BASE64, ".notes", folder.getRoot().getPath());
        Assert.assertEquals("processed-.notes.txt", dotted.get(0).getName());
    }

    @Test
    public void missingInputNameFallsBackToOutput() throws Exception {
        List<File> written = FileOutputWriter.write(Arrays.asList(
                new FileOutput(b64("a"), "REDACTED_FILE", DeidentifyFileDataFormat.PDF),
                new FileOutput(b64("b"), "ENTITIES", null)),
                TestDeidentifySource.BASE64, null, folder.getRoot().getPath());
        Assert.assertEquals("processed-output.pdf", written.get(0).getName());
        Assert.assertEquals("processed-entities-output.json", written.get(1).getName());
    }

    // ---- directory and output-type branches ---------------------------------------------------

    @Test
    public void nullOutputTypeWritesNothing() throws Exception {
        List<File> written = FileOutputWriter.write(
                Collections.singletonList(new FileOutput(b64("x"), "REDACTED_FILE", DeidentifyFileDataFormat.PDF)),
                null, "invoice.pdf", folder.getRoot().getPath());
        Assert.assertTrue(written.isEmpty());
        Assert.assertEquals(0, folder.getRoot().list().length);
    }

    @Test
    public void nullElementsInTheOutputListAreSkipped() throws Exception {
        List<File> written = FileOutputWriter.write(Arrays.asList(
                null,
                new FileOutput(b64("x"), "REDACTED_TEXT", DeidentifyFileDataFormat.TXT)),
                TestDeidentifySource.BASE64, "notes.txt", folder.getRoot().getPath());
        Assert.assertEquals(1, written.size());
        Assert.assertEquals("processed-notes.txt", written.get(0).getName());
    }

    @Test
    public void blankOutputDirectoryWritesToTheWorkingDirectory() throws Exception {
        File expected = new File("processed-writer-cwd-test.txt");
        try {
            List<File> written = FileOutputWriter.write(
                    Collections.singletonList(new FileOutput(b64("x"), "REDACTED_TEXT", DeidentifyFileDataFormat.TXT)),
                    TestDeidentifySource.BASE64, "writer-cwd-test.txt", "   ");
            Assert.assertEquals(expected, written.get(0));
            Assert.assertNull(written.get(0).getParentFile());
            Assert.assertTrue(expected.isFile());
        } finally {
            Files.deleteIfExists(expected.toPath());
        }
    }

    @Test
    public void nullOutputDirectoryWritesToTheWorkingDirectory() throws Exception {
        File expected = new File("processed-writer-null-dir-test.txt");
        try {
            List<File> written = FileOutputWriter.write(
                    Collections.singletonList(new FileOutput(b64("x"), "REDACTED_TEXT", DeidentifyFileDataFormat.TXT)),
                    TestDeidentifySource.BASE64, "writer-null-dir-test.txt", null);
            Assert.assertEquals(expected, written.get(0));
            Assert.assertTrue(expected.isFile());
        } finally {
            Files.deleteIfExists(expected.toPath());
        }
    }

    @Test
    public void outputDirectoryThatCanBeWrittenButNotListedStillGetsTheFiles() throws Exception {
        File out = folder.newFolder("writeonly");
        org.junit.Assume.assumeTrue("permissions are not enforced here", out.setReadable(false, false));
        try {
            org.junit.Assume.assumeFalse("running as a user that ignores permissions", out.canRead());
            List<File> written = FileOutputWriter.write(
                    Collections.singletonList(new FileOutput(b64("x"), "REDACTED_TEXT", DeidentifyFileDataFormat.TXT)),
                    TestDeidentifySource.BASE64, "notes.txt", out.getPath());
            Assert.assertEquals(1, written.size());
            out.setReadable(true, false);
            Assert.assertEquals("x", new String(Files.readAllBytes(new File(out, "processed-notes.txt").toPath())));
        } finally {
            out.setReadable(true, false);
        }
    }

    @Test
    public void nothingToWriteDoesNotTouchTheOutputDirectory() throws Exception {
        File out = folder.newFolder("locked");
        org.junit.Assume.assumeTrue("permissions are not enforced here", out.setReadable(false, false)
                && out.setExecutable(false, false));
        try {
            List<File> written = FileOutputWriter.write(
                    Arrays.asList(null, new FileOutput(null, "REDACTED_TEXT", DeidentifyFileDataFormat.TXT)),
                    TestDeidentifySource.BASE64, "notes.txt", out.getPath());
            Assert.assertTrue(written.isEmpty());
        } finally {
            out.setExecutable(true, false);
            out.setReadable(true, false);
        }
    }

    @Test
    public void backslashInTheInputNameIsAnOrdinaryCharacterOutsideWindows() throws Exception {
        org.junit.Assume.assumeTrue("backslash is a separator on Windows", File.separatorChar == '/');
        File out = folder.newFolder("out");
        List<File> written = FileOutputWriter.write(
                Collections.singletonList(new FileOutput(b64("x"), "REDACTED_TEXT", DeidentifyFileDataFormat.TXT)),
                TestDeidentifySource.BASE64, "a\\b.txt", out.getPath());
        Assert.assertEquals("processed-a\\b.txt", written.get(0).getName());
        Assert.assertArrayEquals(new String[]{"processed-a\\b.txt"}, out.list());
    }

    @Test
    public void outputDirectoryThatIsAFileIsReportedAsWriteFailure() throws Exception {
        File notADirectory = folder.newFile("blocker");
        try {
            FileOutputWriter.write(
                    Collections.singletonList(new FileOutput(b64("x"), "REDACTED_TEXT", DeidentifyFileDataFormat.TXT)),
                    TestDeidentifySource.BASE64, "notes.txt", notADirectory.getPath());
            Assert.fail("expected SkyflowException");
        } catch (SkyflowException e) {
            Assert.assertTrue(e.getMessage(), e.getMessage().contains(notADirectory.getPath()));
        }
    }

    @Test
    public void existingFilesAreOverwritten() throws Exception {
        File target = new File(folder.getRoot(), "processed-notes.txt");
        Files.write(target.toPath(), "old".getBytes());
        FileOutputWriter.write(
                Collections.singletonList(new FileOutput(b64("new"), "REDACTED_TEXT", DeidentifyFileDataFormat.TXT)),
                TestDeidentifySource.BASE64, "notes.txt", folder.getRoot().getPath());
        Assert.assertEquals("new", new String(Files.readAllBytes(target.toPath())));
    }

    @Test
    public void aLaterFailureLeavesEarlierFilesOnDisk() throws Exception {
        try {
            FileOutputWriter.write(Arrays.asList(
                    new FileOutput(b64("ok"), "REDACTED_FILE", DeidentifyFileDataFormat.PDF),
                    new FileOutput("not base64!", "ENTITIES", null)),
                    TestDeidentifySource.BASE64, "invoice.pdf", folder.getRoot().getPath());
            Assert.fail("expected SkyflowException");
        } catch (SkyflowException e) {
            Assert.assertTrue(e.getMessage(), e.getMessage().contains("processed-entities-invoice.json"));
        }
        Assert.assertTrue(new File(folder.getRoot(), "processed-invoice.pdf").isFile());
        Assert.assertFalse(new File(folder.getRoot(), "processed-entities-invoice.json").exists());
    }

    @Test
    public void nameHelpers() {
        Assert.assertEquals("notes", FileOutputWriter.stripExtension("notes.txt"));
        Assert.assertEquals("archive.tar", FileOutputWriter.stripExtension("archive.tar.gz"));
        Assert.assertEquals("README", FileOutputWriter.stripExtension("README"));
        Assert.assertEquals(".hidden", FileOutputWriter.stripExtension(".hidden"));
        Assert.assertEquals("output", FileOutputWriter.stripExtension(null));
    }

    // ---- untrusted file types and path containment ----------------------------------------------

    private static void assertOnlyFilesInside(File root, List<File> written) throws Exception {
        String rootPath = root.getCanonicalPath();
        for (File file : written) {
            Assert.assertEquals(rootPath, file.getCanonicalFile().getParent());
        }
    }

    @Test
    public void typesWithPathSegmentsAreNeverUsedInTheName() throws Exception {
        File out = folder.newFolder("out");
        List<File> written = FileOutputWriter.write(Arrays.asList(
                new FileOutput(b64("a"), "ENTITIES/../../escaped", null),
                new FileOutput(b64("b"), "../../OBJECT_ENTITIES", null),
                new FileOutput(b64("c"), "ENTITIES\\..\\x", null)),
                TestDeidentifySource.BASE64, "scan.png", out.getPath());

        Assert.assertEquals(3, written.size());
        assertOnlyFilesInside(out, written);
        Assert.assertEquals("processed-scan.bin", written.get(0).getName());
        Assert.assertEquals("processed-scan.1.bin", written.get(1).getName());
        Assert.assertEquals("processed-scan.2.bin", written.get(2).getName());
        Assert.assertArrayEquals(new String[]{"out"}, folder.getRoot().list());
    }

    @Test
    public void collidingTypeWithPathSegmentsIsNotUsedInTheName() throws Exception {
        File out = folder.newFolder("out");
        List<File> written = FileOutputWriter.write(Arrays.asList(
                new FileOutput(b64("a"), "REDACTED_FILE", DeidentifyFileDataFormat.TXT),
                new FileOutput(b64("b"), "x/../../../escaped", DeidentifyFileDataFormat.TXT)),
                TestDeidentifySource.BASE64, "notes.txt", out.getPath());
        assertOnlyFilesInside(out, written);
        Assert.assertEquals("processed-notes.txt", written.get(0).getName());
        Assert.assertEquals("processed-notes.1.txt", written.get(1).getName());
        Assert.assertArrayEquals(new String[]{"out"}, folder.getRoot().list());
    }

    @Test
    public void entityTypesTheSdkDoesNotKnowAreNamedAsBefore() throws Exception {
        List<File> written = FileOutputWriter.write(
                Collections.singletonList(new FileOutput(b64("x"), "MY_ENTITIES", null)),
                TestDeidentifySource.BASE64, "notes.txt", folder.getRoot().getPath());
        Assert.assertEquals("processed-my-entities-notes.json", written.get(0).getName());
    }

    @Test
    public void collidingTypeTheSdkDoesNotKnowIsUsedInTheNameAsBefore() throws Exception {
        List<File> written = FileOutputWriter.write(Arrays.asList(
                new FileOutput(b64("a"), "REDACTED_FILE", DeidentifyFileDataFormat.TXT),
                new FileOutput(b64("b"), "FUTURE_TYPE", DeidentifyFileDataFormat.TXT)),
                TestDeidentifySource.BASE64, "notes.txt", folder.getRoot().getPath());
        Assert.assertEquals("processed-notes.txt", written.get(0).getName());
        Assert.assertEquals("processed-notes.future_type.txt", written.get(1).getName());
    }

    @Test
    public void safeTypeKeepsOnlyFileNameSafeTypes() {
        Assert.assertEquals("entities", FileOutputWriter.safeType("entities"));
        Assert.assertEquals("OBJECT_ENTITIES", FileOutputWriter.safeType(" OBJECT_ENTITIES "));
        Assert.assertEquals("FUTURE-TYPE_2", FileOutputWriter.safeType("FUTURE-TYPE_2"));
        Assert.assertEquals("", FileOutputWriter.safeType(null));
        Assert.assertEquals("", FileOutputWriter.safeType(""));
        Assert.assertEquals("", FileOutputWriter.safeType("ENTITIES/../x"));
        Assert.assertEquals("", FileOutputWriter.safeType("ENTITIES\\x"));
        Assert.assertEquals("", FileOutputWriter.safeType(".."));
        Assert.assertEquals("", FileOutputWriter.safeType("a.b"));
        Assert.assertEquals("", FileOutputWriter.safeType("a\0b"));
    }

    @Test
    public void pathOutsideTheOutputDirectoryIsRefused() throws Exception {
        File out = folder.newFolder("out");
        // "processed-" exists, so without the containment check the write would land in the parent folder
        Assert.assertTrue(new File(out, "processed-").mkdir());
        try {
            FileOutputWriter.write(
                    Collections.singletonList(new FileOutput(b64("x"), "REDACTED_TEXT", DeidentifyFileDataFormat.TXT)),
                    TestDeidentifySource.BASE64, "/../../escaped.txt", out.getPath());
            Assert.fail("expected SkyflowException");
        } catch (SkyflowException e) {
            Assert.assertTrue(e.getMessage(), e.getMessage().contains("outside the output directory"));
        }
        Assert.assertFalse(new File(folder.getRoot(), "escaped.txt").exists());
        Assert.assertArrayEquals(new String[]{"out"}, folder.getRoot().list());
    }

    @Test
    public void symbolicLinkAtTheOutputNameIsNotFollowed() throws Exception {
        File out = folder.newFolder("out");
        File victim = folder.newFile("victim.txt");
        Files.write(victim.toPath(), "original".getBytes());
        try {
            Files.createSymbolicLink(new File(out, "processed-notes.txt").toPath(), victim.toPath());
        } catch (UnsupportedOperationException | java.io.IOException e) {
            org.junit.Assume.assumeNoException("symbolic links are not supported here", e);
        }
        try {
            FileOutputWriter.write(
                    Collections.singletonList(new FileOutput(b64("server bytes"), "REDACTED_TEXT", DeidentifyFileDataFormat.TXT)),
                    TestDeidentifySource.BASE64, "notes.txt", out.getPath());
            Assert.fail("expected SkyflowException");
        } catch (SkyflowException e) {
            Assert.assertTrue(e.getMessage(), e.getMessage().contains("processed-notes.txt"));
        }
        Assert.assertEquals("original", new String(Files.readAllBytes(victim.toPath())));
    }

    private static void linkOrSkip(File link, File target) {
        try {
            Files.createSymbolicLink(link.toPath(), target.toPath());
        } catch (UnsupportedOperationException | java.io.IOException e) {
            org.junit.Assume.assumeNoException("symbolic links are not supported here", e);
        }
    }

    @Test
    public void multiComponentInputNameThroughASymlinkedParentIsRefused() throws Exception {
        File out = folder.newFolder("out");
        File outside = folder.newFolder("outside");
        File victim = new File(outside, "victim.txt");
        Files.write(victim.toPath(), "original".getBytes());
        // out/processed-link -> outside, so "link/victim.txt" would lexically stay inside out/
        linkOrSkip(new File(out, "processed-link"), outside);
        try {
            FileOutputWriter.write(
                    Collections.singletonList(new FileOutput(b64("server bytes"), "REDACTED_TEXT", null)),
                    TestDeidentifySource.BASE64, "link/victim.txt", out.getPath());
            Assert.fail("expected SkyflowException");
        } catch (SkyflowException e) {
            Assert.assertTrue(e.getMessage(), e.getMessage().contains("outside the output directory"));
        }
        Assert.assertEquals("original", new String(Files.readAllBytes(victim.toPath())));
        Assert.assertArrayEquals(new String[]{"victim.txt"}, outside.list());
    }

    @Test
    public void multiComponentInputNameIsRefusedEvenWithoutALink() throws Exception {
        File out = folder.newFolder("out");
        Assert.assertTrue(new File(out, "processed-sub").mkdir());
        String[] inputs = File.separatorChar == '\\'
                ? new String[]{"sub/notes.txt", "sub\\notes.txt"} : new String[]{"sub/notes.txt"};
        for (String input : inputs) {
            try {
                FileOutputWriter.write(
                        Collections.singletonList(new FileOutput(b64("x"), "REDACTED_TEXT", DeidentifyFileDataFormat.TXT)),
                        TestDeidentifySource.BASE64, input, out.getPath());
                Assert.fail("expected SkyflowException for " + input);
            } catch (SkyflowException e) {
                Assert.assertTrue(e.getMessage(), e.getMessage().contains("outside the output directory"));
            }
        }
        Assert.assertEquals(0, new File(out, "processed-sub").list().length);
    }

    @Test
    public void symlinkedOutputDirectoryIsResolvedOnceAndWritesStayInItsTarget() throws Exception {
        File real = folder.newFolder("real");
        File link = new File(folder.getRoot(), "link");
        linkOrSkip(link, real);
        List<File> written = FileOutputWriter.write(
                Collections.singletonList(new FileOutput(b64("x"), "REDACTED_TEXT", DeidentifyFileDataFormat.TXT)),
                TestDeidentifySource.BASE64, "notes.txt", link.getPath());
        Assert.assertEquals(new File(link, "processed-notes.txt"), written.get(0));
        Assert.assertEquals("x", new String(Files.readAllBytes(new File(real, "processed-notes.txt").toPath())));
    }

    @Test
    public void isSingleComponentRejectsSeparatorsAndDotNames() {
        Assert.assertTrue(FileOutputWriter.isSingleComponent("processed-notes.txt"));
        Assert.assertFalse(FileOutputWriter.isSingleComponent(null));
        Assert.assertFalse(FileOutputWriter.isSingleComponent(""));
        Assert.assertFalse(FileOutputWriter.isSingleComponent("."));
        Assert.assertFalse(FileOutputWriter.isSingleComponent(".."));
        Assert.assertFalse(FileOutputWriter.isSingleComponent("a/b"));
        Assert.assertFalse(FileOutputWriter.isSingleComponent("a\\b", '\\'));
        Assert.assertTrue(FileOutputWriter.isSingleComponent("a\\b", '/'));
        Assert.assertTrue(FileOutputWriter.isSingleComponent("a.txt", '\\'));
        Assert.assertFalse(FileOutputWriter.isSingleComponent("a\0b"));
    }

    @Test
    public void outputsWithoutContentAreSkippedAmongOnesWithContent() throws Exception {
        File out = folder.newFolder("out");
        List<File> written = FileOutputWriter.write(
                Arrays.asList(null, new FileOutput(null, "REDACTED_TEXT", DeidentifyFileDataFormat.TXT),
                        new FileOutput(b64("x"), "REDACTED_TEXT", DeidentifyFileDataFormat.TXT)),
                TestDeidentifySource.BASE64, "notes.txt", out.getPath());
        Assert.assertEquals(Collections.singletonList(new File(out, "processed-notes.txt")), written);
    }

    @Test
    public void outputDirectoryThatCannotBeResolvedFailsTheWrite() throws Exception {
        File missing = new File(folder.getRoot(), "missing");
        try {
            FileOutputWriter.writeOutputs(
                    Collections.singletonList(new FileOutput(b64("x"), "REDACTED_TEXT", DeidentifyFileDataFormat.TXT)),
                    "notes", missing);
            Assert.fail("expected SkyflowException");
        } catch (SkyflowException e) {
            Assert.assertTrue(e.getMessage(), e.getMessage().contains(missing.getPath()));
            Assert.assertTrue(e.getCause() instanceof java.nio.file.NoSuchFileException);
        }
        Assert.assertFalse(missing.exists());
    }

    @Test(expected = java.nio.file.NotDirectoryException.class)
    public void openDirectoryReportsErrorsOtherThanAccessDenied() throws Exception {
        File file = folder.newFile("not-a-directory");
        FileOutputWriter.openDirectory(file.toPath());
    }

    @Test
    public void fallbackWriteWithoutSecureStreamWritesAndOverwrites() throws Exception {
        java.nio.file.Path root = folder.getRoot().toPath().toRealPath();
        FileOutputWriter.writeFile(null, root, "processed-a.txt", "first".getBytes());
        FileOutputWriter.writeFile(null, root, "processed-a.txt", "2".getBytes());
        Assert.assertEquals("2", new String(Files.readAllBytes(root.resolve("processed-a.txt"))));
    }

    @Test
    public void fallbackWriteWithoutSecureStreamDoesNotFollowALink() throws Exception {
        java.nio.file.Path root = folder.newFolder("out").toPath().toRealPath();
        File victim = folder.newFile("victim.txt");
        Files.write(victim.toPath(), "original".getBytes());
        linkOrSkip(root.resolve("processed-a.txt").toFile(), victim);
        try {
            FileOutputWriter.writeFile(null, root, "processed-a.txt", "server bytes".getBytes());
            Assert.fail("expected IOException");
        } catch (java.io.IOException expected) {
            // the link is refused, not followed
        }
        Assert.assertEquals("original", new String(Files.readAllBytes(victim.toPath())));
    }
}
