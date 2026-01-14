package ai.opencode.core.permission;

import ai.opencode.core.tool.Tool;
import ai.opencode.core.tool.Tool.ToolContext;
import ai.opencode.core.tool.Tool.ToolExecutionException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class PermissionChecker {
    
    private final PermissionService permissionService;
    
    /**
     * Check permission before tool execution
     */
    public void checkPermission(String toolId, ToolContext context) {
        if (context == null) {
            throw new PermissionException("Tool context is required for permission check");
        }
        
        String agent = context.getAgent();
        if (agent == null || agent.isEmpty()) {
            agent = "default";
        }
        
        PermissionService.Action action = permissionService.evaluate("tool", toolId);
        
        if (action == PermissionService.Action.DENY) {
            throw new PermissionException("Tool '" + toolId + "' is not allowed (global deny)");
        }
        
        // Check agent-specific permissions
        PermissionService.Action agentAction = permissionService.evaluate("agent." + agent, toolId);
        if (agentAction == PermissionService.Action.DENY) {
            throw new PermissionException("Agent '" + agent + "' is not allowed to use tool '" + toolId + "'");
        }
        
        // For ASK action, we would normally prompt the user
        // For now, we'll treat ASK as ALLOW in automated execution
        // In a real implementation, this would require user confirmation
        
        log.debug("Permission granted for agent '{}' to use tool '{}'", agent, toolId);
    }
    
    /**
     * Decorate a tool with permission checking
     */
    public Tool withPermissionCheck(Tool tool) {
        return new Tool() {
            @Override
            public String getId() {
                return tool.getId();
            }
            
            @Override
            public String getDescription() {
                return tool.getDescription();
            }
            
            @Override
            public Map<String, Object> getParameters() {
                return tool.getParameters();
            }
            
            @Override
            public ToolResult execute(Map<String, Object> parameters, ToolContext context) throws ToolExecutionException {
                checkPermission(tool.getId(), context);
                return tool.execute(parameters, context);
            }
        };
    }
}