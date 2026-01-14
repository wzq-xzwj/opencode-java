package ai.opencode.core.tool.impl;

import ai.opencode.core.tool.Tool;
import ai.opencode.core.tool.Tool.ToolResult;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.IOUtils;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
public class BashTool implements Tool {
    
    private static final int DEFAULT_TIMEOUT_MS = 120000; // 2 minutes
    
    @Override
    public String getId() {
        return "bash";
    }
    
    @Override
    public String getDescription() {
        return "Execute a bash command in the project directory and return the output. " +
               "Use this for running shell commands, scripts, build tools, package managers, etc. " +
               "The command runs in the context of the current project directory.";
    }
    
    @Override
    public Map<String, Object> getParameters() {
        Map<String, Object> params = new HashMap<>();
        
        Map<String, Object> commandParam = new HashMap<>();
        commandParam.put("type", "string");
        commandParam.put("description", "The bash command to execute");
        params.put("command", commandParam);
        
        Map<String, Object> timeoutParam = new HashMap<>();
        timeoutParam.put("type", "number");
        timeoutParam.put("description", "Timeout in milliseconds (default: 120000)");
        params.put("timeout", timeoutParam);
        
        return params;
    }
    
    @Override
    public ToolResult execute(Map<String, Object> parameters, ToolContext context) throws ToolExecutionException {
        String command = (String) parameters.get("command");
        if (command == null || command.trim().isEmpty()) {
            throw new ToolExecutionException("Command is required");
        }
        
        int timeout = parameters.containsKey("timeout") ? 
                     ((Number) parameters.get("timeout")).intValue() : DEFAULT_TIMEOUT_MS;
        
        log.info("Executing bash command: {}", command);
        
        try {
            ProcessBuilder processBuilder = new ProcessBuilder();
            
            // Determine shell based on OS
            if (System.getProperty("os.name").toLowerCase().contains("win")) {
                processBuilder.command("cmd.exe", "/c", command);
            } else {
                processBuilder.command("bash", "-c", command);
            }
            
            // Set working directory to current directory or project directory
            processBuilder.directory(new java.io.File(System.getProperty("user.dir")));
            
            Process process = processBuilder.start();
            
            // Read output streams
            StringBuilder outputBuilder = new StringBuilder();
            StringBuilder errorBuilder = new StringBuilder();
            
            Thread outputThread = new Thread(() -> {
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        outputBuilder.append(line).append("\n");
                    }
                } catch (IOException e) {
                    log.error("Error reading process output", e);
                }
            });
            
            Thread errorThread = new Thread(() -> {
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(process.getErrorStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        errorBuilder.append(line).append("\n");
                    }
                } catch (IOException e) {
                    log.error("Error reading process error", e);
                }
            });
            
            outputThread.start();
            errorThread.start();
            
            // Wait for process completion with timeout
            boolean completed = process.waitFor(timeout, TimeUnit.MILLISECONDS);
            
            if (!completed) {
                process.destroyForcibly();
                throw new ToolExecutionException("Command timed out after " + timeout + "ms");
            }
            
            // Wait for reader threads
            outputThread.join(1000);
            errorThread.join(1000);
            
            int exitCode = process.exitValue();
            String output = outputBuilder.toString().trim();
            String error = errorBuilder.toString().trim();
            
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("exitCode", exitCode);
            metadata.put("command", command);
            
            if (exitCode != 0 && !error.isEmpty()) {
                metadata.put("error", error);
            }
            
            String resultText;
            if (!output.isEmpty()) {
                resultText = output;
                if (!error.isEmpty()) {
                    resultText += "\n\nStderr:\n" + error;
                }
            } else if (!error.isEmpty()) {
                resultText = "Command completed with exit code " + exitCode + "\n\nStderr:\n" + error;
            } else {
                resultText = "Command completed with exit code " + exitCode;
            }
            
            // Truncate output if too long
            if (resultText.length() > 30000) {
                resultText = resultText.substring(0, 30000) + "\n\n[Output truncated due to length]";
                metadata.put("truncated", true);
            }
            
            return new ToolResult("bash: " + command, resultText, metadata);
            
        } catch (IOException | InterruptedException e) {
            throw new ToolExecutionException("Failed to execute command: " + e.getMessage(), e);
        }
    }
}