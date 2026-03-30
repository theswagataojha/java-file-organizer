package com.fileorganizer;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for FileOrganizer
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class FileOrganizerTest {

    @TempDir
    Path tempDir;

    // ─── Category Detection Tests ─────────────────────────────────────────────

    @Test
    @Order(1)
    @DisplayName("Image files are categorized correctly")
    void testImageCategory() throws Exception {
        Path img = tempDir.resolve("photo.jpg");
        Files.createFile(img);
        assertEquals("Images", invokeGetCategory(img));
    }

    @Test
    @Order(2)
    @DisplayName("Document files are categorized correctly")
    void testDocumentCategory() throws Exception {
        Path doc = tempDir.resolve("report.pdf");
        Files.createFile(doc);
        assertEquals("Documents", invokeGetCategory(doc));
    }

    @Test
    @Order(3)
    @DisplayName("Java source files go to Code category")
    void testCodeCategory() throws Exception {
        Path code = tempDir.resolve("Main.java");
        Files.createFile(code);
        assertEquals("Code", invokeGetCategory(code));
    }

    @Test
    @Order(4)
    @DisplayName("Unknown extension falls back to Others")
    void testOthersCategory() throws Exception {
        Path unknown = tempDir.resolve("somefile.xyz123");
        Files.createFile(unknown);
        assertEquals("Others", invokeGetCategory(unknown));
    }

    @Test
    @Order(5)
    @DisplayName("File with no extension goes to Others")
    void testNoExtensionCategory() throws Exception {
        Path noExt = tempDir.resolve("Makefile");
        Files.createFile(noExt);
        assertEquals("Others", invokeGetCategory(noExt));
    }

    // ─── Organize Tests ───────────────────────────────────────────────────────

    @Test
    @Order(6)
    @DisplayName("Organize moves files into category subdirectories")
    void testOrganizeMoves() throws IOException {
        Files.writeString(tempDir.resolve("image.png"), "fake png data");
        Files.writeString(tempDir.resolve("notes.txt"), "hello world");
        Files.writeString(tempDir.resolve("script.py"), "print('hi')");

        FileOrganizer organizer = new FileOrganizer(tempDir.toString(), false, false);
        organizer.organizeFiles();

        assertTrue(Files.exists(tempDir.resolve("Images/image.png")));
        assertTrue(Files.exists(tempDir.resolve("Documents/notes.txt")));
        assertTrue(Files.exists(tempDir.resolve("Code/script.py")));
    }

    @Test
    @Order(7)
    @DisplayName("Dry run does NOT move any files")
    void testDryRunNoMove() throws IOException {
        Files.writeString(tempDir.resolve("video.mp4"), "fake video");

        FileOrganizer organizer = new FileOrganizer(tempDir.toString(), true, false);
        organizer.organizeFiles();

        assertTrue(Files.exists(tempDir.resolve("video.mp4")), "File should still be in root");
        assertFalse(Files.exists(tempDir.resolve("Videos/video.mp4")), "Dry run should not create subdir");
    }

    @Test
    @Order(8)
    @DisplayName("Name conflicts are resolved without overwriting")
    void testNameConflict() throws IOException {
        Files.writeString(tempDir.resolve("doc.pdf"), "first");
        Files.createDirectories(tempDir.resolve("Documents"));
        Files.writeString(tempDir.resolve("Documents/doc.pdf"), "already here");

        FileOrganizer organizer = new FileOrganizer(tempDir.toString(), false, false);
        organizer.organizeFiles();

        assertTrue(Files.exists(tempDir.resolve("Documents/doc.pdf")));
        assertTrue(Files.exists(tempDir.resolve("Documents/doc_1.pdf")));
    }

    // ─── Duplicate Detection Tests ────────────────────────────────────────────

    @Test
    @Order(9)
    @DisplayName("Duplicate detection finds identical files")
    void testDuplicateDetection() throws IOException {
        String content = "This is duplicate content";
        Files.writeString(tempDir.resolve("original.txt"), content);
        Files.writeString(tempDir.resolve("copy.txt"), content);
        Files.writeString(tempDir.resolve("unique.txt"), "completely different content");

        // Should run without exception (duplicates are printed, not returned here)
        FileOrganizer organizer = new FileOrganizer(tempDir.toString(), true, false);
        assertDoesNotThrow(organizer::findDuplicates);
    }

    @Test
    @Order(10)
    @DisplayName("Report generation does not throw on valid directory")
    void testReportGeneration() throws IOException {
        Files.writeString(tempDir.resolve("sample.csv"), "a,b,c");
        Files.writeString(tempDir.resolve("app.jar"), "fake jar");

        FileOrganizer organizer = new FileOrganizer(tempDir.toString(), false, false);
        assertDoesNotThrow(organizer::generateReport);
    }

    @Test
    @Order(11)
    @DisplayName("Invalid directory throws IllegalArgumentException")
    void testInvalidDirectory() {
        FileOrganizer organizer = new FileOrganizer("/nonexistent/path/xyz", false, false);
        assertThrows(IllegalArgumentException.class, organizer::organizeFiles);
    }

    // ─── Reflection helper ────────────────────────────────────────────────────

    private String invokeGetCategory(Path file) throws Exception {
        FileOrganizer organizer = new FileOrganizer(tempDir.toString(), true, false);
        Method method = FileOrganizer.class.getDeclaredMethod("getCategoryForFile", Path.class);
        method.setAccessible(true);
        return (String) method.invoke(organizer, file);
    }
}
