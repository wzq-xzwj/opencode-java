package ai.opencode.core.tool.impl;

import ai.opencode.core.tool.Tool;
import ai.opencode.core.tool.Tool.ToolResult;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.*;

@Slf4j
public class GlobTool implements Tool {
    
    @Override
    public String getId() {
        return "glob";
    }
    
    @Override
    public String getDescription() {
        return "Fast file pattern matching. Supports glob patterns like \"**/*.js\" or \"src/**/*.ts\".";
    }
    
    @Override
    public Map<String, Object> getParameters() {
        Map<String, Object> params = new HashMap<>();
        
        Map<String, Object> patternParam = new HashMap<>();
        patternParam.put("type", "string");
        patternParam.put("description", "The glob pattern to match files against");
        params.put("pattern", patternParam);
        
        Map<String, Object> pathParam = new HashMap<>();
        pathParam.put("type", "string");
        pathParam.put("description", "The directory to search in (defaults to current directory)");
        params.put("path", pathParam);
        
        return params;
    }
    
    @Override
    public ToolResult execute(Map<String, Object> parameters, ToolContext context) throws ToolExecutionException {
        String patternStr = (String) parameters.get("pattern");
        String searchPath = (String) parameters.get("path");
        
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
            // Convert glob pattern to regex (simplified)
            String regexPattern = globToRegex(patternStr);
            java.nio.file.PathMatcher pathMatcher = FileSystems.getDefault().getPathMatcher("glob:" + patternStr);
            
            List<FileInfo> matches = new ArrayList<>();
            
            Files.walkFileTree(searchDir, EnumSet.of(FileVisitOption.FOLLOW_LINKS), Integer.MAX_VALUE,
                new SimpleFileVisitor<Path>() {
                    @Override
                    public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                        try {
                            if (pathMatcher.matches(searchDir.relativize(file))) {
                                matches.add(new FileInfo(file, 
                                    attrs.size(), 
                                    attrs.lastModifiedTime().toMillis(),
                                    Files.isDirectory(file)));
                            }
                        } catch (Exception e) {
                            log.debug("Failed to match file: {}", file, e);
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
            matches.sort(Comparator.comparing(FileInfo::getLastModified).reversed());
            
            // Build result
            StringBuilder result = new StringBuilder();
            result.append("Glob search results for pattern: ").append(patternStr).append("\n");
            result.append("Directory: ").append(searchDir.toAbsolutePath()).append("\n");
            result.append("Files found: ").append(matches.size()).append("\n\n");
            
            if (matches.isEmpty()) {
                result.append("No files match the pattern.");
            } else {
                for (FileInfo fileInfo : matches) {
                    Path relativePath = searchDir.relativize(fileInfo.getPath());
                    result.append(relativePath);
                    if (fileInfo.isDirectory()) {
                        result.append("/");
                    }
                    result.append(" (");
                    result.append(formatSize(fileInfo.getSize()));
                    result.append(", ");
                    result.append(new Date(fileInfo.getLastModified()));
                    result.append(")\n");
                }
            }
            
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("pattern", patternStr);
            metadata.put("searchDir", searchDir.toAbsolutePath().toString());
            metadata.put("matchCount", matches.size());
            
            return new ToolResult("glob: " + patternStr, result.toString(), metadata);
            
        } catch (IOException e) {
            throw new ToolExecutionException("Failed to search files: " + e.getMessage(), e);
        } catch (InvalidPathException e) {
            throw new ToolExecutionException("Invalid glob pattern: " + e.getMessage());
        }
    }
    
    private String globToRegex(String glob) {
        // Simplified conversion for common patterns
        String regex = glob
            .replace(".", "\\.")
            .replace("*", ".*")
            .replace("?", ".");
        
        // Handle ** specially
        regex = regex.replace("**.*", ".*"); // **/*.js -> .*\.js
        
        return regex;
    }
    
    private String formatSize(long size) {
        if (size < 1024) {
            return size + " B";
        } else if (size < 1024 * 1024) {
            return String.format("%.1f KB", size / 1024.0);
        } else if (size < 1024 * 1024 * 1024) {
            return String.format("%.1f MB", size / (1024.0 * 1024.0));
        } else {
            return String.format("%.1f GB", size / (1024.0 * 1024.0 * 1024.0));
        }
    }
    
    @lombok.Data
    private static class FileInfo {
        private final Path path;
        private final long size;
        private final long lastModified;
        private final boolean isDirectory;
    }
}