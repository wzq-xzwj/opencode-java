package ai.opencode.core.agent;

import ai.opencode.core.permission.PermissionService;
import lombok.Data;

import java.util.HashMap;
import java.util.Map;

/**
 * Agent definition similar to OpenCode's Agent.Info
 */
@Data
public class Agent {
    
    /**
     * Agent modes
     */
    public enum Mode {
        SUBAGENT,
        PRIMARY,
        ALL
    }
    
    private String id;
    private String name;
    private String description;
    private Mode mode = Mode.PRIMARY;
    private Boolean nativeAgent = false;
    private Boolean hidden = false;
    private Double topP;
    private Double temperature = 0.7;
    private String color;
    
    // Permission rules for this agent
    private PermissionService.Rule[] permissionRules;
    
    // Model configuration
    private ModelConfig model;
    
    // Custom prompt
    private String prompt;
    
    // Additional options
    private Map<String, Object> options = new HashMap<>();
    
    // Number of steps for complex tasks
    private Integer steps;
    
    @Data
    public static class ModelConfig {
        private String providerId;
        private String modelId;
    }
    
    /**
     * Get agent ID (uses name if id not set)
     */
    public String getId() {
        return id != null ? id : name;
    }
    
    /**
     * Check if agent is a subagent
     */
    public boolean isSubagent() {
        return mode == Mode.SUBAGENT;
    }
    
    /**
     * Check if agent is primary
     */
    public boolean isPrimary() {
        return mode == Mode.PRIMARY;
    }
    
    /**
     * Get temperature with default
     */
    public double getEffectiveTemperature() {
        return temperature != null ? temperature : 0.7;
    }
}