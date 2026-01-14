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
public class EditTool implements Tool {
    
    @Override
    public String getId() {
        return "edit";
    }
    
    @Override
    public String getDescription() {
        return "Perform exact string replacements in files. " +
               "This tool replaces specific text in a file with new text.";
    }
    
    @Override
    public Map<String, Object> getParameters() {
        Map<String, Object> params = new HashMap<>();
        params.put("filePath", MapUtils.of(
            "type", "string",
            "description", "The absolute path to the file to modify"
        ));
        params.put("oldString", MapUtils.of(
            "type", "string",
            "description", "The text to replace"
        ));
        params.put("newString", MapUtils.of(
            "type", "string",
            "description", "The text to replace it with (must be different from oldString)"
        ));
        params.put("replaceAll", MapUtils.of(
            "type", "boolean",
            "description", "Replace all occurrences of oldString (default false)"
        ));
        return params;
    }
    
    @Override
    public ToolResult execute(Map<String, Object> parameters, ToolContext context) throws ToolExecutionException {
        String filePathStr = (String) parameters.get("filePath");
        String oldString = (String) parameters.get("oldString");
        String newString = (String) parameters.get("newString");
        Boolean replaceAll = (Boolean) parameters.get("replaceAll");
        
        if (filePathStr == null || filePathStr.trim().isEmpty()) {
            throw new ToolExecutionException("filePath is required");
        }
        
        if (oldString == null) {
            throw new ToolExecutionException("oldString is required");
        }
        
        if (newString == null) {
            throw new ToolExecutionException("newString is required");
        }
        
        if (oldString.equals(newString)) {
            throw new ToolExecutionException("oldString and newString must be different");
        }
        
        Path filePath = Paths.get(filePathStr);
        if (!Files.exists(filePath)) {
            throw new ToolExecutionException("File not found: " + filePathStr);
        }
        
        try {
            // Read original content
            String content = FileUtils.readFileToString(filePath.toFile(), StandardCharsets.UTF_8);
            String originalContent = content;
            
            // Normalize line endings
            content = content.replace("\r\n", "\n");
            
            // Perform replacement
            if (Boolean.TRUE.equals(replaceAll)) {
                if (!content.contains(oldString)) {
                    throw new ToolExecutionException("oldString not found in file");
                }
                content = content.replace(oldString, newString);
            } else {
                int index = content.indexOf(oldString);
                if (index == -1) {
                    throw new ToolExecutionException("oldString not found in file");
                }
                
                // Check if there are multiple occurrences
                int secondIndex = content.indexOf(oldString, index + oldString.length());
                if (secondIndex != -1) {
                    throw new ToolExecutionException(
                        "oldString found multiple times and requires more context to uniquely identify the intended match. " +
                        "Either provide a larger string with more surrounding context to make it unique or use replaceAll to change every instance."
                    );
                }
                
                content = content.substring(0, index) + newString + content.substring(index + oldString.length());
            }
            
            // Write back to file
            FileUtils.writeStringToFile(filePath.toFile(), content, StandardCharsets.UTF_8);
            
            // Create diff output
            String diff = createDiff(originalContent, content);
            
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("filePath", filePathStr);
            metadata.put("oldString", oldString);
            metadata.put("newString", newString);
            metadata.put("replaceAll", Boolean.TRUE.equals(replaceAll));
            
            return new ToolResult("edit: " + filePath.getFileName(), diff, metadata);
            
        } catch (IOException e) {
            throw new ToolExecutionException("Failed to edit file: " + e.getMessage(), e);
        }
    }
    
    private String createDiff(String oldContent, String newContent) {
        String[] oldLines = oldContent.split("\n");
        String[] newLines = newContent.split("\n");
        
        StringBuilder diff = new StringBuilder();
        diff.append("File edited successfully\n\n");
        
        // Simple diff for small files
        if (oldLines.length != newLines.length) {
            diff.append("Line count changed: ").append(oldLines.length).append(" -> ").append(newLines.length).append("\n");
        }
        
        // Show first few lines if file is small
        int linesToShow = Math.min(10, Math.max(oldLines.length, newLines.length));
        if (linesToShow > 0) {
            diff.append("\nFirst ").append(linesToShow).append(" lines:\n");
            for (int i = 0; i < linesToShow; i++) {
                if (i < oldLines.length && i < newLines.length) {
                    if (!oldLines[i].equals(newLines[i])) {
                        diff.append(String.format("%4d", i + 1)).append(" | - ").append(oldLines[i]).append("\n");
                        diff.append(String.format("%4d", i + 1)).append(" | + ").append(newLines[i]).append("\n");
                    } else {
                        diff.append(String.format("%4d", i + 1)).append(" |   ").append(newLines[i]).append("\n");
                    }
                } else if (i < oldLines.length) {
                    diff.append(String.format("%4d", i + 1)).append(" | - ").append(oldLines[i]).append("\n");
                } else if (i < newLines.length) {
                    diff.append(String.format("%4d", i + 1)).append(" | + ").append(newLines[i]).append("\n");
                }
            }
        }
        
        return diff.toString();
    }
}