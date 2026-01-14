package ai.opencode.core.tool.impl;

import ai.opencode.core.tool.Tool;
import ai.opencode.core.tool.Tool.ToolResult;
import ai.opencode.core.util.MapUtils;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FileUtils;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Slf4j
public class CodeSearchTool implements Tool {
    
    @Override
    public String getId() {
        return "codesearch";
    }
    
    @Override
    public String getDescription() {
        return "Search for code patterns in the project directory. " +
               "Use this to find function definitions, classes, imports, " +
               "or specific code patterns across the codebase.";
    }
    
    @Override
    public Map<String, Object> getParameters() {
        Map<String, Object> params = new HashMap<>();
        params.put("pattern", MapUtils.of(
            "type", "string",
            "description", "Regex pattern to search for in file contents"
        ));
        params.put("path", MapUtils.of(
            "type", "string",
            "description", "Directory to search in (defaults to current working directory)"
        ));
        params.put("include", MapUtils.of(
            "type", "string",
            "description", "File pattern to include in search (e.g., \"*.js\", \"*.{ts,tsx}\")"
        ));
        params.put("max_results", MapUtils.of(
            "type", "number",
            "description", "Maximum number of results to return",
            "default", 100
        ));
        return params;
    }
    
    @Override
    public ToolResult execute(Map<String, Object> parameters, ToolContext context) throws ToolExecutionException {
        String pattern = (String) parameters.get("pattern");
        String path = (String) parameters.get("path");
        String include = (String) parameters.get("include");
        Number maxResults = (Number) parameters.get("max_results");
        
        if (pattern == null || pattern.trim().isEmpty()) {
            throw new ToolExecutionException("Pattern is required");
        }
        
        Path searchPath = path != null ? Paths.get(path) : Paths.get(System.getProperty("user.dir"));
        if (!Files.exists(searchPath) || !Files.isDirectory(searchPath)) {
            throw new ToolExecutionException("Path does not exist or is not a directory: " + searchPath);
        }
        
        log.info("CodeSearch tool searching for pattern '{}' in {}", pattern, searchPath);
        
        try {
            Pattern regex = Pattern.compile(pattern);
            List<SearchResult> results = new ArrayList<>();
            
            Files.walkFileTree(searchPath, new SimpleFileVisitor<Path>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                    if (!Files.isRegularFile(file)) {
                        return FileVisitResult.CONTINUE;
                    }
                    
                    // Check include pattern
                    if (include != null && !include.trim().isEmpty()) {
                        String fileName = file.getFileName().toString();
                        if (!matchesIncludePattern(fileName, include)) {
                            return FileVisitResult.CONTINUE;
                        }
                    }
                    
                    // Skip large files
                    try {
                        if (Files.size(file) > 10 * 1024 * 1024) { // 10MB
                            return FileVisitResult.CONTINUE;
                        }
                    } catch (IOException e) {
                        return FileVisitResult.CONTINUE;
                    }
                    
                    // Read file and search for pattern
                    String content;
                    try {
                        content = FileUtils.readFileToString(file.toFile(), StandardCharsets.UTF_8);
                    } catch (IOException e) {
                        return FileVisitResult.CONTINUE;
                    }
                    
                    String[] lines = content.split("\n");
                    for (int i = 0; i < lines.length; i++) {
                        if (regex.matcher(lines[i]).find()) {
                            results.add(new SearchResult(
                                file.toString(),
                                i + 1,
                                lines[i].trim()
                            ));
                            
                            if (maxResults != null && results.size() >= maxResults.intValue()) {
                                return FileVisitResult.TERMINATE;
                            }
                        }
                    }
                    
                    return FileVisitResult.CONTINUE;
                }
                
                @Override
                public FileVisitResult visitFileFailed(Path file, IOException exc) {
                    return FileVisitResult.CONTINUE;
                }
            });
            
            // Format results
            StringBuilder output = new StringBuilder();
            output.append("Code Search Results:\n\n");
            output.append("Pattern: ").append(pattern).append("\n");
            output.append("Path: ").append(searchPath).append("\n");
            output.append("Total matches: ").append(results.size()).append("\n\n");
            
            if (results.isEmpty()) {
                output.append("No matches found.\n");
            } else {
                // Group by file
                Map<String, List<SearchResult>> byFile = results.stream()
                        .collect(Collectors.groupingBy(SearchResult::getFile));
                
                for (Map.Entry<String, List<SearchResult>> entry : byFile.entrySet()) {
                    output.append("File: ").append(entry.getKey()).append("\n");
                    for (SearchResult result : entry.getValue()) {
                        output.append("  Line ")
                              .append(result.getLine())
                              .append(": ")
                              .append(result.getContent())
                              .append("\n");
                    }
                    output.append("\n");
                }
            }
            
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("pattern", pattern);
            metadata.put("path", searchPath.toString());
            metadata.put("include", include);
            metadata.put("totalMatches", results.size());
            metadata.put("maxResults", maxResults != null ? maxResults.intValue() : 100);
            
            return new ToolResult("CodeSearch: " + pattern, output.toString(), metadata);
            
        } catch (IOException e) {
            throw new ToolExecutionException("Failed to search files: " + e.getMessage(), e);
        }
    }
    
    private boolean matchesIncludePattern(String fileName, String includePattern) {
        // Simple glob matching for common patterns
        if (includePattern.contains("*")) {
            String regex = includePattern
                    .replace(".", "\\.")
                    .replace("*", ".*");
            return fileName.matches(regex);
        }
        return fileName.equals(includePattern);
    }
    
    @Data
    private static class SearchResult {
        private final String file;
        private final int line;
        private final String content;
    }
}