package ai.opencode.core.tool.impl;

import ai.opencode.core.tool.Tool;
import ai.opencode.core.util.MapUtils;
import ai.opencode.core.tool.Tool.ToolResult;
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
public class WriteTool implements Tool {
    
    @Override
    public String getId() {
        return "write";
    }
    
    @Override
    public String getDescription() {
        return "Write a file to the filesystem. Overwrites existing file if present.";
    }
    
    @Override
    public Map<String, Object> getParameters() {
        Map<String, Object> params = new HashMap<>();
        params.put("filePath", MapUtils.of(
            "type", "string",
            "description", "The absolute path to the file to write"
        ));
        params.put("content", MapUtils.of(
            "type", "string",
            "description", "The content to write to the file"
        ));
        return params;
    }
    
    @Override
    public ToolResult execute(Map<String, Object> parameters, ToolContext context) throws ToolExecutionException {
        String filePathStr = (String) parameters.get("filePath");
        String content = (String) parameters.get("content");
        
        if (filePathStr == null || filePathStr.trim().isEmpty()) {
            throw new ToolExecutionException("filePath is required");
        }
        
        if (content == null) {
            content = ""; // Allow empty files
        }
        
        Path filePath = Paths.get(filePathStr);
        
        try {
            // Check if parent directory exists
            Path parentDir = filePath.getParent();
            if (parentDir != null && !Files.exists(parentDir)) {
                Files.createDirectories(parentDir);
            }
            
            // Check if file already exists
            boolean fileExists = Files.exists(filePath);
            
            // Write file
            FileUtils.writeStringToFile(filePath.toFile(), content, StandardCharsets.UTF_8);
            
            // Get file stats
            long fileSize = Files.size(filePath);
            long lineCount = content.split("\n", -1).length;
            
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("filePath", filePathStr);
            metadata.put("fileSize", fileSize);
            metadata.put("lineCount", lineCount);
            metadata.put("overwritten", fileExists);
            
            String result = String.format(
                "File %s successfully: %s\n" +
                "Size: %d bytes\n" +
                "Lines: %d\n" +
                "Path: %s",
                fileExists ? "overwritten" : "created",
                filePath.getFileName(),
                fileSize,
                lineCount,
                filePath.toAbsolutePath()
            );
            
            return new ToolResult("write: " + filePath.getFileName(), result, metadata);
            
        } catch (IOException e) {
            throw new ToolExecutionException("Failed to write file: " + e.getMessage(), e);
        }
    }
}