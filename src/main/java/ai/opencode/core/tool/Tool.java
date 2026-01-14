package ai.opencode.core.tool;

import lombok.Data;

import java.util.Map;

/**
 * Tool interface similar to OpenCode's Tool.Info
 */
public interface Tool {
    
    /**
     * Get tool ID
     */
    String getId();
    
    /**
     * Get tool description
     */
    String getDescription();
    
    /**
     * Get parameter schema (simplified as map for now)
     */
    Map<String, Object> getParameters();
    
    /**
     * Execute the tool
     */
    ToolResult execute(Map<String, Object> parameters, ToolContext context) throws ToolExecutionException;
    
    @Data
    class ToolResult {
        private String title;
        private String output;
        private Map<String, Object> metadata;
        
        public ToolResult(String title, String output) {
            this.title = title;
            this.output = output;
        }
        
        public ToolResult(String title, String output, Map<String, Object> metadata) {
            this.title = title;
            this.output = output;
            this.metadata = metadata;
        }
    }
    
    @Data
    class ToolContext {
        private String sessionId;
        private String messageId;
        private String agent;
        private String callId;
        private Map<String, Object> extra;
    }
    
    class ToolExecutionException extends Exception {
        public ToolExecutionException(String message) {
            super(message);
        }
        
        public ToolExecutionException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}