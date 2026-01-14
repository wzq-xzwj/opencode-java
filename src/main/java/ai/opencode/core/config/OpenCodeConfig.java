package ai.opencode.core.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
@Component
@ConfigurationProperties(prefix = "opencode")
@JsonIgnoreProperties(ignoreUnknown = true)
public class OpenCodeConfig {
    
    // AI Providers configuration
    private Map<String, ProviderConfig> providers = new HashMap<>();
    
    // Default model
    private String defaultProvider = "openai";
    private String defaultModel = "gpt-4";
    
    // Agent configurations
    private Map<String, AgentConfig> agents = new HashMap<>();
    
    // Tool permissions
    private Map<String, Object> permissions = new HashMap<>();
    
    // Project directories
    private List<String> directories = new ArrayList<>();
    
    // Experimental features
    private ExperimentalConfig experimental;
    
    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ProviderConfig {
        private String apiKey;
        private String baseUrl;
        private Map<String, Object> options = new HashMap<>();
        private Map<String, ModelConfig> models = new HashMap<>();
    }
    
    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ModelConfig {
        private String id;
        private String name;
        private String provider;
        private ModelLimits limits;
        private ModelCost cost;
        private Map<String, Object> options = new HashMap<>();
        private Map<String, Object> variants;
        
        @Data
        public static class ModelLimits {
            private int context = 128000;
            private int output = 32000;
        }
        
        @Data
        public static class ModelCost {
            private double input;
            private double output;
        }
    }
    
    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class AgentConfig {
        private String name;
        private String description;
        private String mode = "primary";
        private String prompt;
        private Double temperature;
        private Double topP;
        private Map<String, Object> options = new HashMap<>();
        private Map<String, Object> permission = new HashMap<>();
        private ModelSelection model;
        
        @Data
        public static class ModelSelection {
            private String providerID;
            private String modelID;
        }
    }
    
    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ExperimentalConfig {
        private Boolean openTelemetry;
        private Boolean batchTool;
        private Boolean continueLoopOnDeny;
    }
}