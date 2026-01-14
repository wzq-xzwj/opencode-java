package ai.opencode.core.ai.provider;

import ai.opencode.core.config.OpenCodeConfig;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
// import dev.langchain4j.model.anthropic.AnthropicChatModel;
// import dev.langchain4j.model.google.vertexai.GoogleVertexAiChatModel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProviderService {
    
    private final OpenCodeConfig config;
    private final Map<String, ChatLanguageModel> modelCache = new HashMap<>();
    
    /**
     * Get a language model by provider and model ID
     */
    public ChatLanguageModel getLanguageModel(String providerId, String modelId) {
        String cacheKey = providerId + ":" + modelId;
        if (modelCache.containsKey(cacheKey)) {
            return modelCache.get(cacheKey);
        }
        
        OpenCodeConfig.ProviderConfig providerConfig = config.getProviders().get(providerId);
        if (providerConfig == null) {
            throw new IllegalArgumentException("Provider not found: " + providerId);
        }
        
        OpenCodeConfig.ModelConfig modelConfig = providerConfig.getModels().get(modelId);
        if (modelConfig == null) {
            throw new IllegalArgumentException("Model not found: " + modelId + " for provider: " + providerId);
        }
        
        ChatLanguageModel model = createModel(providerId, providerConfig, modelConfig);
        modelCache.put(cacheKey, model);
        return model;
    }
    
    private ChatLanguageModel createModel(String providerId, 
                                         OpenCodeConfig.ProviderConfig providerConfig,
                                         OpenCodeConfig.ModelConfig modelConfig) {
        String apiKey = providerConfig.getApiKey();
        if (apiKey == null || apiKey.isEmpty()) {
            throw new IllegalStateException("API key not configured for provider: " + providerId);
        }
        
        String provider = providerId.toLowerCase();
        switch (provider) {
            case "openai":
                return createOpenAIModel(apiKey, modelConfig, providerConfig.getBaseUrl());
            // case "anthropic":
            //     return createAnthropicModel(apiKey, modelConfig, providerConfig.getBaseUrl());
            // case "google-vertex-ai":
            // case "googlevertexai":
            // case "google":
            //     return createGoogleVertexAiModel(apiKey, modelConfig, providerConfig);
            case "deepseek":
                return createDeepSeekModel(apiKey, modelConfig, providerConfig.getBaseUrl());
            case "anthropic":
            case "google-vertex-ai":
            case "googlevertexai":
            case "google":
                throw new IllegalArgumentException("Provider " + providerId + " is not supported in this build. Please add the required dependencies.");
            default:
                throw new IllegalArgumentException("Unsupported provider: " + providerId);
        }
    }
    
    private ChatLanguageModel createOpenAIModel(String apiKey, 
                                               OpenCodeConfig.ModelConfig modelConfig,
                                               String baseUrl) {
        return OpenAiChatModel.builder()
                .apiKey(apiKey)
                .modelName(modelConfig.getId())
                .temperature(0.7)
                .maxTokens(modelConfig.getLimits().getOutput())
                .timeout(Duration.ofSeconds(60))
                .baseUrl(baseUrl != null ? baseUrl : "https://api.openai.com/v1")
                .build();
    }
    
    /*
    private ChatLanguageModel createAnthropicModel(String apiKey,
                                                   OpenCodeConfig.ModelConfig modelConfig,
                                                   String baseUrl) {
        return AnthropicChatModel.builder()
                .apiKey(apiKey)
                .modelName(modelConfig.getId())
                .temperature(0.7)
                .maxTokens(modelConfig.getLimits().getOutput())
                .timeout(Duration.ofSeconds(60))
                .baseUrl(baseUrl != null ? baseUrl : "https://api.anthropic.com")
                .build();
    }
    */
    
    /*
    private ChatLanguageModel createGoogleVertexAiModel(String apiKey,
                                                       OpenCodeConfig.ModelConfig modelConfig,
                                                       OpenCodeConfig.ProviderConfig providerConfig) {
        // Google Vertex AI requires project ID and location
        String projectId = (String) providerConfig.getOptions().getOrDefault("projectId", "");
        String location = (String) providerConfig.getOptions().getOrDefault("location", "us-central1");
        
        return GoogleVertexAiChatModel.builder()
                .projectId(projectId)
                .location(location)
                .modelName(modelConfig.getId())
                .temperature(0.7)
                .maxOutputTokens(modelConfig.getLimits().getOutput())
                .timeout(Duration.ofSeconds(60))
                .build();
    }
    */
    
    private ChatLanguageModel createDeepSeekModel(String apiKey,
                                                 OpenCodeConfig.ModelConfig modelConfig,
                                                 String baseUrl) {
        // DeepSeek uses OpenAI-compatible API
        return OpenAiChatModel.builder()
                .apiKey(apiKey)
                .modelName(modelConfig.getId())
                .temperature(0.7)
                .maxTokens(modelConfig.getLimits().getOutput())
                .timeout(Duration.ofSeconds(60))
                .baseUrl(baseUrl != null ? baseUrl : "https://api.deepseek.com")
                .build();
    }
    
    /**
     * Get default model from configuration
     */
    public ChatLanguageModel getDefaultModel() {
        return getLanguageModel(config.getDefaultProvider(), config.getDefaultModel());
    }
    
    /**
     * Clear model cache
     */
    public void clearCache() {
        modelCache.clear();
    }
}