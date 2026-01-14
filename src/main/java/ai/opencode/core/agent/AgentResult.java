package ai.opencode.core.agent;

import lombok.Builder;
import lombok.Data;
import lombok.Singular;

import java.util.List;
import java.util.Map;

/**
 * Result of agent execution
 */
@Data
@Builder
public class AgentResult {
    
    /**
     * Agent's text output
     */
    private String output;
    
    /**
     * Tool calls made during execution
     */
    @Singular("toolCall")
    private List<ToolCall> toolCalls;
    
    /**
     * Execution metadata
     */
    @Singular("metadataEntry")
    private Map<String, Object> metadata;
    
    /**
     * Whether execution completed successfully
     */
    private boolean success;
    
    /**
     * Error message if execution failed
     */
    private String error;
    
    /**
     * Execution time in milliseconds
     */
    private long executionTime;
    
    /**
     * Create a successful result with output
     */
    public static AgentResult success(String output) {
        return AgentResult.builder()
                .output(output)
                .success(true)
                .build();
    }
    
    /**
     * Create a successful result with output and tool calls
     */
    public static AgentResult success(String output, List<ToolCall> toolCalls) {
        return AgentResult.builder()
                .output(output)
                .toolCalls(toolCalls)
                .success(true)
                .build();
    }
    
    /**
     * Create a failed result
     */
    public static AgentResult failure(String error) {
        return AgentResult.builder()
                .error(error)
                .success(false)
                .build();
    }
    
    /**
     * Check if result has tool calls
     */
    public boolean hasToolCalls() {
        return toolCalls != null && !toolCalls.isEmpty();
    }
    
    /**
     * Tool call representation
     */
    @Data
    @Builder
    public static class ToolCall {
        private String toolId;
        private Map<String, Object> arguments;
        private Object result;
        private boolean success;
        private String error;
        private long executionTime;
        
        /**
         * Create a successful tool call
         */
        public static ToolCall success(String toolId, Map<String, Object> arguments, Object result) {
            return ToolCall.builder()
                    .toolId(toolId)
                    .arguments(arguments)
                    .result(result)
                    .success(true)
                    .build();
        }
        
        /**
         * Create a failed tool call
         */
        public static ToolCall failure(String toolId, Map<String, Object> arguments, String error) {
            return ToolCall.builder()
                    .toolId(toolId)
                    .arguments(arguments)
                    .error(error)
                    .success(false)
                    .build();
        }
    }
}