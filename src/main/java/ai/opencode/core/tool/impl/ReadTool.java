package ai.opencode.core.tool.impl;

import ai.opencode.core.tool.Tool;
import ai.opencode.core.tool.Tool.ToolResult;
import ai.opencode.core.util.MapUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FileUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

@Slf4j
public class ReadTool implements Tool {
    
    @Override
    public String getId() {
        return "read";
    }
    
    @Override
    public String getDescription() {
        return "Read a file from the filesystem. Returns the file contents with line numbers.";
    }
    
    @Override
    public Map<String, Object> getParameters() {
        Map<String, Object> params = new HashMap<>();
        params.put("filePath", MapUtils.of(
            "type", "string",
            "description", "The absolute path to the file to read"
        ));
        params.put("offset", MapUtils.of(
            "type", "number",
            "description", "The line number to start reading from (0-based)"
        ));
        params.put("limit", MapUtils.of(
            "type", "number",
            "description", "The number of lines to read (defaults to 2000)"
        ));
        return params;
    }
    
    @Override
    public ToolResult execute(Map<String, Object> parameters, ToolContext context) throws ToolExecutionException {
        String filePathStr = (String) parameters.get("filePath");
        if (filePathStr == null || filePathStr.trim().isEmpty()) {
            throw new ToolExecutionException("filePath is required");
        }
        
        Path filePath = Paths.get(filePathStr);
        if (!Files.exists(filePath)) {
            throw new ToolExecutionException("File not found: " + filePathStr);
        }
        
        if (!Files.isRegularFile(filePath)) {
            throw new ToolExecutionException("Path is not a file: " + filePathStr);
        }
        
        try {
            long fileSize = Files.size(filePath);
            if (fileSize > 10 * 1024 * 1024) { // 10MB limit
                throw new ToolExecutionException("File is too large (>10MB): " + filePathStr);
            }
            
            int offset = parameters.containsKey("offset") ? 
                        ((Number) parameters.get("offset")).intValue() : 0;
            int limit = parameters.containsKey("limit") ? 
                       ((Number) parameters.get("limit")).intValue() : 2000;
            
            // Read file content
            String content = FileUtils.readFileToString(filePath.toFile(), StandardCharsets.UTF_8);
            String[] lines = content.split("\n", -1);
            
            // Apply offset and limit
            int start = Math.max(0, offset);
            int end = Math.min(lines.length, start + limit);
            
            StringBuilder result = new StringBuilder();
            result.append("File: ").append(filePathStr).append("\n");
            result.append("Size: ").append(fileSize).append(" bytes\n");
            result.append("Lines: ").append(lines.length).append("\n");
            result.append("Showing lines ").append(start + 1).append(" to ").append(end).append("\n\n");
            
            for (int i = start; i < end; i++) {
                result.append(String.format("%6d", i + 1)).append(" | ").append(lines[i]).append("\n");
            }
            
            if (end < lines.length) {
                result.append("\n[File continues, ").append(lines.length - end).append(" more lines]");
            }
            
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("filePath", filePathStr);
            metadata.put("fileSize", fileSize);
            metadata.put("totalLines", lines.length);
            metadata.put("startLine", start + 1);
            metadata.put("endLine", end);
            
            return new ToolResult("read: " + filePath.getFileName(), result.toString(), metadata);
            
        } catch (IOException e) {
            throw new ToolExecutionException("Failed to read file: " + e.getMessage(), e);
        }
    }
}