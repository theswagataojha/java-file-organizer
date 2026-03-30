package com.fileorganizer;

import java.io.*;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.stream.Collectors;

/**
 * FileOrganizer - A Java Automation Utility
 * Organizes files by type and detects duplicate files using MD5 hashing.
 *
 * Author: Swagata Ojha
 * Course: Programming in Java
 */
public class FileOrganizer {

    // Category → file extension mappings
    private static final Map<String, List<String>> CATEGORY_MAP = new LinkedHashMap<>();

    static {
        CATEGORY_MAP.put("Images",      Arrays.asList("jpg", "jpeg", "png", "gif", "bmp", "svg", "webp", "tiff", "ico"));
        CATEGORY_MAP.put("Documents",   Arrays.asList("pdf", "doc", "docx", "txt", "odt", "rtf", "md", "tex"));
        CATEGORY_MAP.put("Videos",      Arrays.asList("mp4", "mkv", "avi", "mov", "wmv", "flv", "webm", "m4v"));
        CATEGORY_MAP.put("Audio",       Arrays.asList("mp3", "wav", "flac", "aac", "ogg", "wma", "m4a"));
        CATEGORY_MAP.put("Archives",    Arrays.asList("zip", "rar", "tar", "gz", "7z", "bz2", "xz"));
        CATEGORY_MAP.put("Code",        Arrays.asList("java", "py", "js", "ts", "html", "css", "cpp", "c", "h", "cs", "rb", "go", "php", "swift", "kt", "rs"));
        CATEGORY_MAP.put("Spreadsheets",Arrays.asList("xls", "xlsx", "csv", "ods"));
        CATEGORY_MAP.put("Executables", Arrays.asList("exe", "msi", "sh", "bat", "app", "jar", "apk"));
        CATEGORY_MAP.put("Fonts",       Arrays.asList("ttf", "otf", "woff", "woff2", "eot"));
        CATEGORY_MAP.put("Data",        Arrays.asList("json", "xml", "yaml", "yml", "sql", "db", "sqlite"));
    }

    private final Path targetDirectory;
    private final boolean dryRun;
    private final boolean verbose;

    private int filesOrganized = 0;
    private int duplicatesFound = 0;
    private int filesSkipped = 0;
    private final List<String> log = new ArrayList<>();

    public FileOrganizer(String directoryPath, boolean dryRun, boolean verbose) {
        this.targetDirectory = Paths.get(directoryPath);
        this.dryRun = dryRun;
        this.verbose = verbose;
    }

    /**
     * Organize files in the target directory into category subdirectories.
     */
    public void organizeFiles() throws IOException {
        if (!Files.exists(targetDirectory) || !Files.isDirectory(targetDirectory)) {
            throw new IllegalArgumentException("Invalid directory: " + targetDirectory);
        }

        printBanner();

        List<Path> files = Files.list(targetDirectory)
                .filter(Files::isRegularFile)
                .collect(Collectors.toList());

        if (files.isEmpty()) {
            System.out.println("  No files found in: " + targetDirectory);
            return;
        }

        System.out.printf("  Found %d file(s) to process.%n%n", files.size());

        for (Path file : files) {
            String category = getCategoryForFile(file);
            Path destDir = targetDirectory.resolve(category);
            Path destFile = destDir.resolve(file.getFileName());

            if (!dryRun) {
                Files.createDirectories(destDir);
                // Handle name collision
                destFile = resolveNameConflict(destFile);
                Files.move(file, destFile, StandardCopyOption.ATOMIC_MOVE);
            }

            String msg = String.format("  [%s] %s  →  %s/",
                    category, file.getFileName(), category);
            if (verbose || dryRun) System.out.println(msg);
            log.add(msg);
            filesOrganized++;
        }

        printSummary("organize");
    }

    /**
     * Scan directory recursively and find duplicate files using MD5 hash.
     */
    public void findDuplicates() throws IOException {
        if (!Files.exists(targetDirectory) || !Files.isDirectory(targetDirectory)) {
            throw new IllegalArgumentException("Invalid directory: " + targetDirectory);
        }

        printBanner();
        System.out.println("  Scanning for duplicate files (MD5 hashing)...\n");

        Map<String, List<Path>> hashToFiles = new HashMap<>();

        Files.walkFileTree(targetDirectory, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                try {
                    String hash = computeMD5(file);
                    hashToFiles.computeIfAbsent(hash, k -> new ArrayList<>()).add(file);
                } catch (IOException | NoSuchAlgorithmException e) {
                    System.err.println("  [WARN] Could not hash: " + file.getFileName());
                    filesSkipped++;
                }
                return FileVisitResult.CONTINUE;
            }
        });

        List<Map.Entry<String, List<Path>>> duplicates = hashToFiles.entrySet().stream()
                .filter(e -> e.getValue().size() > 1)
                .collect(Collectors.toList());

        if (duplicates.isEmpty()) {
            System.out.println("  ✅ No duplicate files found!");
        } else {
            System.out.printf("  ⚠️  Found %d duplicate group(s):%n%n", duplicates.size());
            for (Map.Entry<String, List<Path>> entry : duplicates) {
                System.out.println("  Hash: " + entry.getKey().substring(0, 12) + "...");
                for (Path p : entry.getValue()) {
                    System.out.println("    → " + targetDirectory.relativize(p));
                    duplicatesFound++;
                }
                System.out.println();
            }

            if (!dryRun) {
                System.out.println("  Removing duplicates (keeping first occurrence)...");
                for (Map.Entry<String, List<Path>> entry : duplicates) {
                    List<Path> copies = entry.getValue();
                    for (int i = 1; i < copies.size(); i++) {
                        Files.delete(copies.get(i));
                        String msg = "  [DELETED] " + copies.get(i).getFileName();
                        System.out.println(msg);
                        log.add(msg);
                    }
                }
            }
        }

        printSummary("duplicate");
    }

    /**
     * Generate a plain-text report of current directory structure and stats.
     */
    public void generateReport() throws IOException {
        System.out.println("\n  ════════════════════════════════════════");
        System.out.println("         DIRECTORY REPORT");
        System.out.println("  ════════════════════════════════════════");
        System.out.println("  Directory : " + targetDirectory.toAbsolutePath());
        System.out.println();

        if (!Files.exists(targetDirectory)) {
            System.out.println("  [ERROR] Directory does not exist.");
            return;
        }

        Map<String, Long> categoryCount = new LinkedHashMap<>();
        long[] totalSize = {0};
        long[] totalFiles = {0};

        Files.walkFileTree(targetDirectory, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                String cat = getCategoryForFile(file);
                categoryCount.merge(cat, 1L, Long::sum);
                totalSize[0] += attrs.size();
                totalFiles[0]++;
                return FileVisitResult.CONTINUE;
            }
        });

        System.out.printf("  %-20s  %s%n", "Category", "Files");
        System.out.println("  " + "-".repeat(35));
        categoryCount.forEach((cat, count) ->
                System.out.printf("  %-20s  %d%n", cat, count));
        System.out.println("  " + "-".repeat(35));
        System.out.printf("  %-20s  %d%n", "TOTAL FILES", totalFiles[0]);
        System.out.printf("  %-20s  %.2f MB%n", "TOTAL SIZE", totalSize[0] / (1024.0 * 1024.0));
        System.out.println("  ════════════════════════════════════════\n");
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private String getCategoryForFile(Path file) {
        String name = file.getFileName().toString();
        int dotIndex = name.lastIndexOf('.');
        if (dotIndex < 0) return "Others";

        String ext = name.substring(dotIndex + 1).toLowerCase();
        for (Map.Entry<String, List<String>> entry : CATEGORY_MAP.entrySet()) {
            if (entry.getValue().contains(ext)) return entry.getKey();
        }
        return "Others";
    }

    private Path resolveNameConflict(Path destination) {
        if (!Files.exists(destination)) return destination;

        String fileName = destination.getFileName().toString();
        int dotIndex = fileName.lastIndexOf('.');
        String baseName = (dotIndex >= 0) ? fileName.substring(0, dotIndex) : fileName;
        String extension = (dotIndex >= 0) ? fileName.substring(dotIndex) : "";

        int counter = 1;
        Path candidate;
        do {
            candidate = destination.getParent().resolve(baseName + "_" + counter + extension);
            counter++;
        } while (Files.exists(candidate));

        return candidate;
    }

    private String computeMD5(Path file) throws IOException, NoSuchAlgorithmException {
        MessageDigest md = MessageDigest.getInstance("MD5");
        try (InputStream is = Files.newInputStream(file)) {
            byte[] buffer = new byte[8192];
            int bytesRead;
            while ((bytesRead = is.read(buffer)) != -1) {
                md.update(buffer, 0, bytesRead);
            }
        }
        byte[] digest = md.digest();
        StringBuilder sb = new StringBuilder();
        for (byte b : digest) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    private void printBanner() {
        System.out.println("\n  ╔════════════════════════════════════════╗");
        System.out.println("  ║      Java File Organizer Utility       ║");
        System.out.println("  ╚════════════════════════════════════════╝");
        System.out.println("  Directory : " + targetDirectory.toAbsolutePath());
        System.out.println("  Mode      : " + (dryRun ? "DRY RUN (no changes)" : "LIVE"));
        System.out.println();
    }

    private void printSummary(String mode) {
        System.out.println("\n  ── Summary ─────────────────────────────");
        if (mode.equals("organize")) {
            System.out.println("  Files organized : " + filesOrganized);
            System.out.println("  Files skipped   : " + filesSkipped);
        } else {
            System.out.println("  Duplicates found: " + duplicatesFound);
            System.out.println("  Files skipped   : " + filesSkipped);
        }
        if (dryRun) System.out.println("  [DRY RUN] No actual changes were made.");
        System.out.println("  ─────────────────────────────────────────\n");
    }

    // ─── Entry Point ──────────────────────────────────────────────────────────

    public static void main(String[] args) {
        System.out.println("╔══════════════════════════════════════════════╗");
        System.out.println("║    Java File Organizer & Duplicate Finder    ║");
        System.out.println("║         BYOP — Java Course Project           ║");
        System.out.println("╚══════════════════════════════════════════════╝\n");

        if (args.length < 2) {
            printUsage();
            System.exit(1);
        }

        String command   = args[0];
        String directory = args[1];
        boolean dryRun   = Arrays.asList(args).contains("--dry-run");
        boolean verbose  = Arrays.asList(args).contains("--verbose");

        FileOrganizer organizer = new FileOrganizer(directory, dryRun, verbose);

        try {
            switch (command.toLowerCase()) {
                case "organize":
                    organizer.organizeFiles();
                    break;
                case "duplicates":
                    organizer.findDuplicates();
                    break;
                case "report":
                    organizer.generateReport();
                    break;
                case "all":
                    organizer.generateReport();
                    organizer.findDuplicates();
                    organizer.organizeFiles();
                    break;
                default:
                    System.err.println("[ERROR] Unknown command: " + command);
                    printUsage();
                    System.exit(1);
            }
        } catch (Exception e) {
            System.err.println("[ERROR] " + e.getMessage());
            if (verbose) e.printStackTrace();
            System.exit(1);
        }
    }

    private static void printUsage() {
        System.out.println("Usage:");
        System.out.println("  java -jar FileOrganizer.jar <command> <directory> [options]\n");
        System.out.println("Commands:");
        System.out.println("  organize    Move files into category subfolders");
        System.out.println("  duplicates  Find (and optionally delete) duplicate files");
        System.out.println("  report      Show a summary report of the directory");
        System.out.println("  all         Run report + duplicates + organize\n");
        System.out.println("Options:");
        System.out.println("  --dry-run   Preview changes without modifying any files");
        System.out.println("  --verbose   Print detailed output\n");
        System.out.println("Examples:");
        System.out.println("  java -jar FileOrganizer.jar organize ~/Downloads");
        System.out.println("  java -jar FileOrganizer.jar duplicates ~/Documents --dry-run");
        System.out.println("  java -jar FileOrganizer.jar report ~/Desktop");
    }
}
