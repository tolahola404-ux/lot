import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.io.*;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.*;

public class CopyProject {

    // ── SKIP THESE FOLDERS ENTIRELY ──────────────────────────────────────────
    static final Set<String> SKIP_DIRS = new HashSet<>(Arrays.asList(
        "target", ".git", ".idea", ".settings", ".mvn",
        "node_modules", "bin", "out", "build", ".vscode",
        "verification", "verificationResources", "log"
    ));

    // ── SKIP THESE FILE EXTENSIONS ────────────────────────────────────────────
    static final Set<String> SKIP_EXTS = new HashSet<>(Arrays.asList(
        "class", "jar", "war", "ear", "zip", "rar",
        "png", "jpg", "jpeg", "gif", "ico", "bmp",
        "pdf", "docx", "xlsx", "exe", "dll", "so",
        "json", "bat"
    ));

    // ── SKIP THESE SPECIFIC FILE NAMES ───────────────────────────────────────
    static final Set<String> SKIP_NAMES = new HashSet<>(Arrays.asList(
        "CopyProject.java", "CopyProject.class",
        "ErrorLog.log", "debug.log", "OverallReport.json", "DetailedReport.json"
    ));

    // ── ONLY READ FILES IN THESE PRIORITY FOLDERS ─────────────────────────────
    // If project has src/ folder — only read src/, pom.xml, properties
    // If no src/ folder — read everything not skipped
    static final Set<String> TEXT_EXTS = new HashSet<>(Arrays.asList(
        "java", "xml", "properties", "sql", "txt", "md",
        "json", "yaml", "yml", "html", "css", "js",
        "gradle", "pom", "sh", "cfg", "ini", "toml",
        "env", "jsp", "ftl"
    ));

    static StringBuilder output  = new StringBuilder();
    static List<String>  allPaths = new ArrayList<>();
    static Path          rootPath;
    static boolean       hasSrcFolder = false;

    public static void main(String[] args) throws Exception {
        String projectPath = args.length > 0 ? args[0] : ".";
        rootPath = Paths.get(projectPath).toAbsolutePath().normalize();

        System.out.println("\n Reading project: " + rootPath.getFileName());

        // Check if src/ folder exists
        hasSrcFolder = Files.exists(rootPath.resolve("src"));

        // Collect all relevant file paths
        collectPaths(rootPath);
        Collections.sort(allPaths);

        // Build output
        output.append("[Project: ").append(rootPath.getFileName()).append("]\n");
        output.append("Location: ").append(rootPath).append("\n");
        output.append("Files: ").append(allPaths.size()).append("\n\n");

        // Project structure tree
        output.append("PROJECT STRUCTURE:\n");
        output.append("-".repeat(50)).append("\n");
        for (String p : allPaths) {
            output.append("  ").append(p).append("\n");
        }
        output.append("\n").append("=".repeat(60)).append("\n\n");

        // File contents
        int count = 0;
        for (String relativePath : allPaths) {
            Path   filePath = rootPath.resolve(relativePath);
            String ext      = getExtension(relativePath);

            output.append("=== ").append(relativePath).append(" ===\n");

            if (TEXT_EXTS.contains(ext) || ext.isEmpty()) {
                try {
                    String content = new String(Files.readAllBytes(filePath));
                    output.append(content);
                    if (!content.endsWith("\n")) output.append("\n");
                } catch (Exception e) {
                    output.append("[Could not read: ").append(e.getMessage()).append("]\n");
                }
            } else {
                output.append("[Binary — skipped]\n");
            }
            output.append("\n");

            count++;
            System.out.println(" Read " + count + "/" + allPaths.size()
                    + ": " + relativePath);
        }

        String result = output.toString();

        // ── OUTPUT 1: Copy to clipboard ───────────────────────────────────────
        try {
            StringSelection selection = new StringSelection(result);
            Toolkit.getDefaultToolkit().getSystemClipboard()
                   .setContents(selection, null);
            System.out.println("\n Copied to clipboard!");
        } catch (Exception e) {
            System.out.println("\n Could not copy to clipboard: " + e.getMessage());
        }

        // ── OUTPUT 2: Save to project_content.txt ────────────────────────────
        Path outFile = rootPath.resolve("project_content.txt");
        Files.write(outFile, result.getBytes());
        System.out.println(" Saved to: " + outFile);
        System.out.println(" Size: " + result.length() + " characters");
        System.out.println("\n HOW TO USE:");
        System.out.println(" 1. Open project_content.txt in Notepad");
        System.out.println(" 2. Ctrl+A to select all");
        System.out.println(" 3. Ctrl+C to copy");
        System.out.println(" 4. Paste into Notes app with your question");
        System.out.println("\n Press Enter to close...");
        new BufferedReader(new InputStreamReader(System.in)).readLine();
    }

    static void collectPaths(Path root) throws IOException {
        Files.walkFileTree(root, new SimpleFileVisitor<Path>() {

            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes a) {
                String name = dir.getFileName().toString();

                // Always skip these
                if (SKIP_DIRS.contains(name) || name.startsWith("."))
                    return FileVisitResult.SKIP_SUBTREE;

                // If project has src/ folder — skip everything outside src/
                // except root level files like pom.xml
                if (hasSrcFolder && !dir.equals(root)) {
                    String rel = root.relativize(dir).toString().replace("\\", "/");
                    // Allow src/ and its children
                    if (!rel.startsWith("src")) {
                        return FileVisitResult.SKIP_SUBTREE;
                    }
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes a) {
                String name = file.getFileName().toString();
                String ext  = getExtension(name);

                // Skip hidden, binary, noise files
                if (name.startsWith("."))       return FileVisitResult.CONTINUE;
                if (SKIP_EXTS.contains(ext))    return FileVisitResult.CONTINUE;
                if (SKIP_NAMES.contains(name))  return FileVisitResult.CONTINUE;

                // If has src/ folder — also include root level pom.xml
                if (hasSrcFolder) {
                    String rel = root.relativize(file).toString().replace("\\", "/");
                    boolean inSrc    = rel.startsWith("src/");
                    boolean rootFile = !rel.contains("/") &&
                            (name.equals("pom.xml") || name.endsWith(".properties")
                             || name.endsWith(".gradle") || name.endsWith(".xml"));
                    if (!inSrc && !rootFile) return FileVisitResult.CONTINUE;
                }

                String relative = root.relativize(file).toString().replace("\\", "/");
                allPaths.add(relative);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    static String getExtension(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) return "";
        return filename.substring(dot + 1).toLowerCase();
    }
}
