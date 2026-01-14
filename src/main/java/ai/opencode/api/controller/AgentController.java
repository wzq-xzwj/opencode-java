package ai.opencode.api.controller;

import ai.opencode.core.agent.*;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST API for agent operations
 */
@Slf4j
@RestController
@RequestMapping("/agent")
@RequiredArgsConstructor
public class AgentController {
    
    private final AgentService agentService;
    private final AgentExecutor agentExecutor;
    
    /**
     * List all available agents
     */
    @GetMapping
    public ResponseEntity<List<Agent>> listAgents(
            @RequestParam(required = false) String mode) {
        
        List<Agent> agents;
        if (mode != null) {
            try {
                Agent.Mode agentMode = Agent.Mode.valueOf(mode.toUpperCase());
                agents = agentService.getAgentsByMode(agentMode);
            } catch (IllegalArgumentException e) {
                return ResponseEntity.badRequest().build();
            }
        } else {
            agents = agentService.getAllAgents();
        }
        
        return ResponseEntity.ok(agents);
    }
    
    /**
     * Get agent by ID
     */
    @GetMapping("/{agentId}")
    public ResponseEntity<Agent> getAgent(@PathVariable String agentId) {
        Agent agent = agentService.getAgent(agentId);
        if (agent == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(agent);
    }
    
    /**
     * Execute an agent
     */
    @PostMapping("/{agentId}/execute")
    public ResponseEntity<AgentResult> executeAgent(
            @PathVariable String agentId,
            @RequestBody ExecuteRequest request) {
        
        log.info("Executing agent: {} with input: {}", agentId, request.getInput());
        
        // Create agent context
        AgentContext context = AgentContext.builder()
                .sessionId(request.getSessionId())
                .messageId(request.getMessageId())
                .directory(request.getDirectory())
                .extra(request.getExtra())
                .build();
        
        // Execute agent
        AgentResult result = agentExecutor.execute(agentId, request.getInput(), context);
        
        return ResponseEntity.ok(result);
    }
    
    /**
     * Check if agent exists
     */
    @GetMapping("/{agentId}/exists")
    public ResponseEntity<Boolean> agentExists(@PathVariable String agentId) {
        boolean exists = agentService.hasAgent(agentId);
        return ResponseEntity.ok(exists);
    }
    
    /**
     * Get agents by mode
     */
    @GetMapping("/mode/{mode}")
    public ResponseEntity<List<Agent>> getAgentsByMode(@PathVariable String mode) {
        try {
            Agent.Mode agentMode = Agent.Mode.valueOf(mode.toUpperCase());
            List<Agent> agents = agentService.getAgentsByMode(agentMode);
            return ResponseEntity.ok(agents);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }
    
    /**
     * Execute request DTO
     */
    @Data
    public static class ExecuteRequest {
        private String input;
        private String sessionId;
        private String messageId;
        private String directory;
        private Map<String, Object> extra;
    }
}