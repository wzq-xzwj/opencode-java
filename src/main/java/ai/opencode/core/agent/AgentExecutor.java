package ai.opencode.core.agent;

import ai.opencode.core.ai.provider.ProviderService;
import ai.opencode.core.permission.PermissionService;
import ai.opencode.core.tool.Tool;
import ai.opencode.core.tool.ToolRegistry;
import ai.opencode.core.tool.Tool.ToolContext;
import ai.opencode.core.tool.Tool.ToolResult;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.ToolExecutionResultMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.output.Response;
import dev.langchain4j.service.AiServices;

import dev.langchain4j.service.TokenStream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Executes agents with AI and tool integration
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AgentExecutor {
    
    private final AgentService agentService;
    private final ToolRegistry toolRegistry;
    private final ProviderService providerService;
    private final PermissionService permissionService;
    
    /**
     * Execute an agent with the given input and context
     */
    public AgentResult execute(String agentId, String input, AgentContext context) {
        Instant start = Instant.now();
        
        try {
            Agent agent = agentService.getAgent(agentId);
            if (agent == null) {
                return AgentResult.failure("Agent not found: " + agentId);
            }
            
            log.debug("Executing agent: {} with input: {}", agentId, input);
            
            // Prepare tools for this agent
            Map<String, Tool> availableTools = getAvailableToolsForAgent(agent);
            if (availableTools.isEmpty()) {
                log.warn("No tools available for agent: {}", agentId);
            }
            
            // Get AI model for this agent
            ChatLanguageModel model = getModelForAgent(agent);
            
            // Create AI service with tools
            AgentAssistant assistant = createAssistant(agent, model, availableTools, context);
            
            // Execute with the assistant
            String output = assistant.chat(input);
            
            // For now, we'll capture tool calls from memory if needed
            // In a more advanced implementation, we would track tool calls during execution
            
            long executionTime = Duration.between(start, Instant.now()).toMillis();
            
            return AgentResult.builder()
                    .output(output)
                    .executionTime(executionTime)
                    .metadataEntry("agentId", agentId)
                    .metadataEntry("model", agent.getModel() != null ? 
                            agent.getModel().getModelId() : "default")
                    .success(true)
                    .build();
                    
        } catch (Exception e) {
            log.error("Failed to execute agent: {}", agentId, e);
            return AgentResult.failure("Execution failed: " + e.getMessage());
        }
    }
    
    /**
     * Execute agent with streaming response
     */
    public void executeStreaming(String agentId, String input, AgentContext context,
                                 StreamCallback callback) {
        // TODO: Implement streaming execution
        throw new UnsupportedOperationException("Streaming execution not yet implemented");
    }
    
    /**
     * Get tools available for the agent based on permissions
     */
    private Map<String, Tool> getAvailableToolsForAgent(Agent agent) {
        Map<String, Tool> allTools = toolRegistry.getAllTools();
        Map<String, Tool> availableTools = new HashMap<>();
        
        for (Map.Entry<String, Tool> entry : allTools.entrySet()) {
            String toolId = entry.getKey();
            Tool tool = entry.getValue();
            
            // Check agent-specific permissions
            boolean allowed = isToolAllowedForAgent(agent, toolId);
            if (allowed) {
                availableTools.put(toolId, tool);
            }
        }
        
        log.debug("Available tools for agent {}: {}", agent.getId(), availableTools.keySet());
        return availableTools;
    }
    
    /**
     * Check if a tool is allowed for the agent based on permission rules
     */
    private boolean isToolAllowedForAgent(Agent agent, String toolId) {
        // Check agent-specific permission rules first
        if (agent.getPermissionRules() != null) {
            for (PermissionService.Rule rule : agent.getPermissionRules()) {
                if (matchesPermission(rule, toolId)) {
                    return rule.getAction() == PermissionService.Action.ALLOW;
                }
            }
        }
        
        // Check global permissions
        PermissionService.Action action = permissionService.evaluate("tool", toolId);
        if (action == PermissionService.Action.DENY) {
            return false;
        }
        
        // Default to allow if no explicit deny
        return true;
    }
    
    /**
     * Check if permission rule matches tool ID
     */
    private boolean matchesPermission(PermissionService.Rule rule, String toolId) {
        String pattern = rule.getPattern();
        if ("*".equals(pattern)) {
            return true;
        }
        
        // Simple wildcard matching
        if (pattern.contains("*")) {
            String regex = pattern.replace(".", "\\.").replace("*", ".*");
            return toolId.matches(regex);
        }
        
        return toolId.equals(pattern);
    }
    
    /**
     * Get AI model for the agent
     */
    private ChatLanguageModel getModelForAgent(Agent agent) {
        Agent.ModelConfig modelConfig = agent.getModel();
        
        String providerId = modelConfig != null ? modelConfig.getProviderId() : null;
        String modelId = modelConfig != null ? modelConfig.getModelId() : null;
        
        // Use default model if not specified
        if (providerId == null || modelId == null) {
            // Get default from configuration (would need access to config)
            providerId = "openai";
            modelId = "gpt-4";
        }
        
        try {
            return providerService.getLanguageModel(providerId, modelId);
        } catch (Exception e) {
            log.error("Failed to get model for agent {}: {}/{}", 
                     agent.getId(), providerId, modelId, e);
            throw new RuntimeException("Failed to initialize AI model", e);
        }
    }
    
    /**
     * Create AI assistant with tools
     */
    private AgentAssistant createAssistant(Agent agent, ChatLanguageModel model, 
                                         Map<String, Tool> tools, AgentContext agentContext) {
        // Convert tools to LangChain4j format
        List<dev.langchain4j.agent.tool.Tool> lc4jTools = convertTools(tools, agent, agentContext);
        
        // Create system prompt
        String systemPrompt = buildSystemPrompt(agent);
        
        // Create chat memory and add system message
        ChatMemory memory = MessageWindowChatMemory.withMaxMessages(20);
        memory.add(new SystemMessage(systemPrompt));
        
        // Build AI service
        return AiServices.builder(AgentAssistant.class)
                .chatLanguageModel(model)
                .tools(lc4jTools)
                .chatMemory(memory)
                // temperature setting may not be available in LangChain4j 0.26.1
                // .temperature(agent.getEffectiveTemperature())
                .build();
    }
    
    /**
     * Convert our Tool objects to LangChain4j Tool format
     */
    private List<dev.langchain4j.agent.tool.Tool> convertTools(Map<String, Tool> tools, Agent agent, 
                                                               AgentContext agentContext) {
        // TODO: Implement proper tool conversion for LangChain4j
        // For now, return empty list to allow compilation
        log.warn("Tool integration is disabled for compilation");
        return new ArrayList<>();
    }
    
    /**
     * Build system prompt for the agent
     */
    private String buildSystemPrompt(Agent agent) {
        StringBuilder prompt = new StringBuilder();
        
        // Add agent-specific prompt if provided
        if (agent.getPrompt() != null && !agent.getPrompt().isEmpty()) {
            prompt.append(agent.getPrompt()).append("\n\n");
        }
        
        // Add default instructions
        prompt.append("You are an AI assistant specialized in software development tasks. ")
              .append("You have access to various tools to help with coding, file operations, ")
              .append("and system tasks. Always think step by step and use tools when needed.");
        
        return prompt.toString();
    }
    
    /**
     * Agent assistant interface for LangChain4j
     */
    interface AgentAssistant {
        String chat(String message);
    }
    
    /**
     * Callback for streaming responses
     */
    public interface StreamCallback {
        void onToken(String token);
        void onComplete();
        void onError(Throwable error);
    }
}