package ai.opencode.core.agent;

import ai.opencode.core.config.OpenCodeConfig;
import ai.opencode.core.permission.PermissionService;
import javax.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AgentService {
    
    private final OpenCodeConfig config;
    private final PermissionService permissionService;
    
    private final Map<String, Agent> agents = new HashMap<>();
    
    @PostConstruct
    public void init() {
        loadAgentsFromConfig();
        log.info("Loaded {} agents", agents.size());
    }
    
    /**
     * Load agents from configuration
     */
    private void loadAgentsFromConfig() {
        Map<String, OpenCodeConfig.AgentConfig> agentConfigs = config.getAgents();
        if (agentConfigs == null || agentConfigs.isEmpty()) {
            log.warn("No agents configured");
            return;
        }
        
        for (Map.Entry<String, OpenCodeConfig.AgentConfig> entry : agentConfigs.entrySet()) {
            String agentId = entry.getKey();
            OpenCodeConfig.AgentConfig agentConfig = entry.getValue();
            
            try {
                Agent agent = convertToAgent(agentId, agentConfig);
                agents.put(agent.getId(), agent);
                log.debug("Loaded agent: {}", agent.getId());
            } catch (Exception e) {
                log.error("Failed to load agent: {}", agentId, e);
            }
        }
    }
    
    /**
     * Convert configuration to Agent object
     */
    private Agent convertToAgent(String agentId, OpenCodeConfig.AgentConfig agentConfig) {
        Agent agent = new Agent();
        agent.setId(agentId);
        agent.setName(agentConfig.getName() != null ? agentConfig.getName() : agentId);
        agent.setDescription(agentConfig.getDescription());
        
        // Set mode
        if (agentConfig.getMode() != null) {
            try {
                agent.setMode(Agent.Mode.valueOf(agentConfig.getMode().toUpperCase()));
            } catch (IllegalArgumentException e) {
                log.warn("Invalid agent mode: {}, using default PRIMARY", agentConfig.getMode());
                agent.setMode(Agent.Mode.PRIMARY);
            }
        }
        
        // Set temperature
        if (agentConfig.getTemperature() != null) {
            agent.setTemperature(agentConfig.getTemperature());
        }
        
        // Set topP
        if (agentConfig.getTopP() != null) {
            agent.setTopP(agentConfig.getTopP());
        }
        
        // Set model configuration
        if (agentConfig.getModel() != null) {
            Agent.ModelConfig modelConfig = new Agent.ModelConfig();
            modelConfig.setProviderId(agentConfig.getModel().getProviderID());
            modelConfig.setModelId(agentConfig.getModel().getModelID());
            agent.setModel(modelConfig);
        }
        
        // Set prompt
        agent.setPrompt(agentConfig.getPrompt());
        
        // Set options
        if (agentConfig.getOptions() != null) {
            agent.setOptions(agentConfig.getOptions());
        }
        
        // Set steps
        // Note: OpenCodeConfig.AgentConfig doesn't have steps field, need to check options
        if (agentConfig.getOptions() != null && agentConfig.getOptions().containsKey("steps")) {
            Object steps = agentConfig.getOptions().get("steps");
            if (steps instanceof Number) {
                agent.setSteps(((Number) steps).intValue());
            }
        }
        
        // Convert permission rules
        if (agentConfig.getPermission() != null) {
            List<PermissionService.Rule> rules = permissionService.getRules().stream()
                    .filter(rule -> rule.getPermission().startsWith("agent." + agentId) || 
                                   rule.getPermission().equals("*"))
                    .collect(Collectors.toList());
            agent.setPermissionRules(rules.toArray(new PermissionService.Rule[0]));
        }
        
        return agent;
    }
    
    /**
     * Get agent by ID
     */
    public Agent getAgent(String agentId) {
        return agents.get(agentId);
    }
    
    /**
     * Get all agents
     */
    public List<Agent> getAllAgents() {
        return new ArrayList<>(agents.values());
    }
    
    /**
     * Get agents by mode
     */
    public List<Agent> getAgentsByMode(Agent.Mode mode) {
        return agents.values().stream()
                .filter(agent -> agent.getMode() == mode)
                .collect(Collectors.toList());
    }
    
    /**
     * Check if agent exists
     */
    public boolean hasAgent(String agentId) {
        return agents.containsKey(agentId);
    }
    
    /**
     * Register a new agent (for dynamic registration)
     */
    public void registerAgent(Agent agent) {
        agents.put(agent.getId(), agent);
        log.info("Registered agent: {}", agent.getId());
    }
    
    /**
     * Unregister an agent
     */
    public void unregisterAgent(String agentId) {
        agents.remove(agentId);
        log.info("Unregistered agent: {}", agentId);
    }
}