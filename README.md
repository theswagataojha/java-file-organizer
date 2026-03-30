# Java File Organizer & Duplicate Finder

> A command-line Java automation utility that organizes cluttered directories by file type and detects duplicate files using MD5 hashing.

---

## Problem Statement

Most users accumulate hundreds of unorganized files in directories like `Downloads`, `Desktop`, or shared folders. Manually sorting them wastes time and cluttered directories make finding files difficult. Additionally, duplicate files silently consume disk space.

This tool **automates both problems** with a single Java command.

---

## Features

| Feature | Description |
|---|---|
| Auto-Organize | Moves files into category folders (Images, Documents, Code, Videos, etc.) |
| Duplicate Detection | Finds duplicate files using MD5 checksums |
| Duplicate Removal | Deletes duplicates while keeping one original |
| Directory Report | Displays a summary of file types and total size |
| Dry Run Mode | Preview all changes without touching any file |
| 10+ Categories | Images, Documents, Videos, Audio, Archives, Code, Spreadsheets, Executables, Fonts, Data, Others |
| Conflict Safety | Renames files automatically to avoid overwriting |

---

## Tech Stack

- **Language:** Java 11+
- **Build Tool:** Maven 3.6+
- **Testing:** JUnit 5
- **Core Libraries:** `java.nio.file`, `java.security.MessageDigest` (all standard JDK — no external dependencies)

---

## Prerequisites

- Java JDK 11 or above
- Maven 3.6 or above

Check your versions:
```bash
java -version
mvn -version
```

---

## Setup & Installation

### 1. Clone the Repository
```bash
git clone https://github.com/theswagataojha/java-file-organizer.git
cd java-file-organizer
```

### 2. Build the Project
```bash
mvn clean package
```
This creates `target/FileOrganizer.jar`.

### 3. Run It
```bash
java -jar target/FileOrganizer.jar <command> <directory> [options]
```

---

## Usage

### Commands

```
organize    →  Move files into category subfolders
duplicates  →  Find (and optionally delete) duplicate files  
report      →  Show a summary of the directory
all         →  Run report + duplicates + organize together
```

### Options

```
--dry-run   →  Preview changes without modifying any files
--verbose   →  Print detailed output for every file
```

### Examples

```bash
# Preview organizing ~/Downloads without making changes
java -jar target/FileOrganizer.jar organize ~/Downloads --dry-run

# Actually organize the Downloads folder
java -jar target/FileOrganizer.jar organize ~/Downloads

# Find duplicates in Documents (preview only)
java -jar target/FileOrganizer.jar duplicates ~/Documents --dry-run

# Find AND delete duplicates
java -jar target/FileOrganizer.jar duplicates ~/Documents

# Generate a directory report
java -jar target/FileOrganizer.jar report ~/Desktop

# Run everything at once
java -jar target/FileOrganizer.jar all ~/Downloads
```

---

## Output Structure

After running `organize`, your directory will look like:

```
Downloads/
├── Images/
│   ├── photo1.jpg
│   └── screenshot.png
├── Documents/
│   ├── report.pdf
│   └── notes.txt
├── Videos/
│   └── tutorial.mp4
├── Code/
│   └── Main.java
├── Archives/
│   └── project.zip
└── Others/
    └── unknownfile.xyz
```

---

## Running Tests

```bash
mvn test
```

Tests cover:
- Category detection for all file types
- Organize logic with temp directories
- Dry-run behavior (no files moved)
- Name conflict resolution
- Duplicate detection
- Edge cases (no extension, invalid directory)

---

## Project Structure

```
FileOrganizer/
├── src/
│   ├── main/java/com/fileorganizer/
│   │   └── FileOrganizer.java       ← Core logic
│   └── test/java/com/fileorganizer/
│       └── FileOrganizerTest.java   ← JUnit 5 tests
├── pom.xml                          ← Maven build config
└── README.md
```

---

## Safety Guarantees

- **`--dry-run`** always previews before committing
- **Name conflict handling** — existing files are never overwritten; duplicates are renamed `file_1.ext`, `file_2.ext`, etc.
- The tool only moves/deletes files — it never modifies file contents

---

## Author

**Swagata Ojha**  
B.Tech — Computer Science Engineering (Specialization in AI&ML)  
VIT Bhopal University  
Programming in Java — BYOP Capstone Project

---

## License

This project is licensed under the MIT License.
