package ai.opencode.core.tool.impl;

import ai.opencode.core.tool.Tool;
import ai.opencode.core.tool.Tool.ToolResult;
import ai.opencode.core.util.MapUtils;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.Map;

@Slf4j
public class TaskTool implements Tool {
    
    @Override
    public String getId() {
        return "task";
    }
    
    @Override
    public String getDescription() {
        return "Launch a new agent to handle complex, multistep tasks autonomously. " +
               "Use this for research, exploration, documentation, or any task requiring " +
               "multiple steps or parallel execution.";
    }
    
    @Override
    public Map<String, Object> getParameters() {
        Map<String, Object> params = new HashMap<>();
        params.put("description", MapUtils.of(
            "type", "string",
            "description", "Brief description of the task (3-5 words)"
        ));
        params.put("prompt", MapUtils.of(
            "type", "string",
            "description", "The task for the agent to perform"
        ));
        params.put("subagent_type", MapUtils.of(
            "type", "string",
            "description", "Type of agent to use: general, explore, docs",
            "enum", new String[]{"general", "explore", "docs"}
        ));
        params.put("session_id", MapUtils.of(
            "type", "string",
            "description", "Existing Task session to continue (optional)"
        ));
        params.put("command", MapUtils.of(
            "type", "string",
            "description", "The command that triggered this task (optional)"
        ));
        return params;
    }
    
    @Override
    public ToolResult execute(Map<String, Object> parameters, ToolContext context) throws ToolExecutionException {
        String description = (String) parameters.get("description");
        String prompt = (String) parameters.get("prompt");
        String subagentType = (String) parameters.get("subagent_type");
        String sessionId = (String) parameters.get("session_id");
        String command = (String) parameters.get("command");
        
        if (prompt == null || prompt.trim().isEmpty()) {
            throw new ToolExecutionException("Prompt is required");
        }
        
        log.info("Task tool executing: description={}, subagentType={}", description, subagentType);
        
        // For now, simulate task execution
        // In a real implementation, this would launch a separate agent process
        
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("description", description);
        metadata.put("subagent_type", subagentType);
        metadata.put("session_id", sessionId);
        metadata.put("command", command);
        metadata.put("simulated", true);
        
        String output = "Task execution initiated:\n\n" +
                       "Description: " + (description != null ? description : "N/A") + "\n" +
                       "Agent Type: " + (subagentType != null ? subagentType : "general") + "\n" +
                       "Prompt: " + prompt + "\n\n" +
                       "Note: Task execution is simulated. In a full implementation, " +
                       "this would launch an autonomous agent to handle the task.";
        
        return new ToolResult("Task: " + description, output, metadata);
    }
}