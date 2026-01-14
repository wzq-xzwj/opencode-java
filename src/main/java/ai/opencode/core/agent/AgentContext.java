package ai.opencode.core.agent;

import lombok.Builder;
import lombok.Data;

import java.util.HashMap;
import java.util.Map;

/**
 * Execution context for agent operations
 */
@Data
@Builder
public class AgentContext {
    
    /**
     * Session ID (optional)
     */
    private String sessionId;
    
    /**
     * Message ID (optional)
     */
    private String messageId;
    
    /**
     * Working directory for file operations
     */
    private String directory;
    
    /**
     * Additional context data
     */
    @Builder.Default
    private Map<String, Object> extra = new HashMap<>();
    
    /**
     * Create a simple context with directory only
     */
    public static AgentContext simple(String directory) {
        return AgentContext.builder()
                .directory(directory)
                .build();
    }
    
    /**
     * Create context from session information
     */
    public static AgentContext fromSession(String sessionId, String directory) {
        return AgentContext.builder()
                .sessionId(sessionId)
                .directory(directory)
                .build();
    }
    
    /**
     * Get extra value by key
     */
    @SuppressWarnings("unchecked")
    public <T> T getExtra(String key) {
        return (T) extra.get(key);
    }
    
    /**
     * Set extra value
     */
    public void setExtra(String key, Object value) {
        extra.put(key, value);
    }
    
    /**
     * Check if extra contains key
     */
    public boolean hasExtra(String key) {
        return extra.containsKey(key);
    }
}