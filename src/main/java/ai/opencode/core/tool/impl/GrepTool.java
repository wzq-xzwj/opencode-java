package ai.opencode.core.tool.impl;

import ai.opencode.core.tool.Tool;
import ai.opencode.core.util.MapUtils;
import ai.opencode.core.tool.Tool.ToolResult;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.*;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

@Slf4j
public class GrepTool implements Tool {
    
    @Override
    public String getId() {
        return "grep";
    }
    
    @Override
    public String getDescription() {
        return "Search file contents using regular expressions. " +
               "Returns file paths and line numbers with matches.";
    }
    
    @Override
    public Map<String, Object> getParameters() {
        Map<String, Object> params = new HashMap<>();
        params.put("pattern", MapUtils.of(
            "type", "string",
            "description", "The regex pattern to search for in file contents"
        ));
        params.put("path", MapUtils.of(
            "type", "string",
            "description", "The directory to search in (defaults to current directory)"
        ));
        params.put("include", MapUtils.of(
            "type", "string",
            "description", "File pattern to include in the search (e.g., \"*.js\", \"*.{ts,tsx}\")"
        ));
        return params;
    }
    
    @Override
    public ToolResult execute(Map<String, Object> parameters, ToolContext context) throws ToolExecutionException {
        String patternStr = (String) parameters.get("pattern");
        String searchPath = (String) parameters.get("path");
        String includePattern = (String) parameters.get("include");
        
        if (patternStr == null || patternStr.trim().isEmpty()) {
            throw new ToolExecutionException("pattern is required");
        }
        
        Path searchDir;
        if (searchPath != null && !searchPath.trim().isEmpty()) {
            searchDir = Paths.get(searchPath);
        } else {
            searchDir = Paths.get(System.getProperty("user.dir"));
        }
        
        if (!Files.exists(searchDir) || !Files.isDirectory(searchDir)) {
            throw new ToolExecutionException("Search path is not a valid directory: " + searchDir);
        }
        
        try {
            Pattern pattern = Pattern.compile(patternStr);
            List<FileMatch> matches = new ArrayList<>();
            
            // Simple file visitor for search
            Files.walkFileTree(searchDir, EnumSet.of(FileVisitOption.FOLLOW_LINKS), Integer.MAX_VALUE,
                new SimpleFileVisitor<Path>() {
                    @Override
                    public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                        if (shouldIncludeFile(file, includePattern)) {
                            searchInFile(file, pattern, matches);
                        }
                        return FileVisitResult.CONTINUE;
                    }
                    
                    @Override
                    public FileVisitResult visitFileFailed(Path file, IOException exc) {
                        log.debug("Failed to visit file: {}", file, exc);
                        return FileVisitResult.CONTINUE;
                    }
                });
            
            // Sort by modification time (newest first)
            matches.sort(Comparator.comparing(FileMatch::getLastModified).reversed());
            
            // Build result
            StringBuilder result = new StringBuilder();
            result.append("Search results for pattern: ").append(patternStr).append("\n");
            result.append("Directory: ").append(searchDir.toAbsolutePath()).append("\n");
            result.append("Files searched: ").append(countFiles(searchDir, includePattern)).append("\n");
            result.append("Matches found: ").append(matches.size()).append("\n\n");
            
            if (matches.isEmpty()) {
                result.append("No matches found.");
            } else {
                for (FileMatch match : matches) {
                    result.append("File: ").append(searchDir.relativize(match.getFile())).append("\n");
                    result.append("Modified: ").append(new Date(match.getLastModified())).append("\n");
                    for (LineMatch lineMatch : match.getLineMatches()) {
                        result.append(String.format("  %4d: %s\n", lineMatch.getLineNumber(), lineMatch.getLine()));
                    }
                    result.append("\n");
                }
            }
            
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("pattern", patternStr);
            metadata.put("searchDir", searchDir.toAbsolutePath().toString());
            metadata.put("matchCount", matches.size());
            
            return new ToolResult("grep: " + patternStr, result.toString(), metadata);
            
        } catch (PatternSyntaxException e) {
            throw new ToolExecutionException("Invalid regex pattern: " + e.getMessage());
        } catch (IOException e) {
            throw new ToolExecutionException("Failed to search files: " + e.getMessage(), e);
        }
    }
    
    private boolean shouldIncludeFile(Path file, String includePattern) {
        if (includePattern == null || includePattern.trim().isEmpty()) {
            return true;
        }
        
        String fileName = file.getFileName().toString();
        
        // Simple pattern matching for now
        if (includePattern.startsWith("*.")) {
            String extension = includePattern.substring(1);
            return fileName.endsWith(extension);
        }
        
        // TODO: Implement more complex pattern matching
        return true;
    }
    
    private void searchInFile(Path file, Pattern pattern, List<FileMatch> matches) throws IOException {
        try {
            List<String> lines = Files.readAllLines(file);
            List<LineMatch> lineMatches = new ArrayList<>();
            
            for (int i = 0; i < lines.size(); i++) {
                if (pattern.matcher(lines.get(i)).find()) {
                    lineMatches.add(new LineMatch(i + 1, lines.get(i)));
                }
            }
            
            if (!lineMatches.isEmpty()) {
                matches.add(new FileMatch(file, Files.getLastModifiedTime(file).toMillis(), lineMatches));
            }
        } catch (IOException e) {
            log.debug("Failed to read file: {}", file, e);
        }
    }
    
    private int countFiles(Path dir, String includePattern) throws IOException {
        final int[] count = {0};
        Files.walkFileTree(dir, EnumSet.of(FileVisitOption.FOLLOW_LINKS), Integer.MAX_VALUE,
            new SimpleFileVisitor<Path>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                    if (shouldIncludeFile(file, includePattern)) {
                        count[0]++;
                    }
                    return FileVisitResult.CONTINUE;
                }
            });
        return count[0];
    }
    
    @lombok.Data
    private static class FileMatch {
        private final Path file;
        private final long lastModified;
        private final List<LineMatch> lineMatches;
    }
    
    @lombok.Data
    private static class LineMatch {
        private final int lineNumber;
        private final String line;
    }
}