package ai.opencode.core.tool;

import ai.opencode.core.permission.PermissionChecker;
import ai.opencode.core.tool.impl.*;
import javax.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class ToolRegistry {
    
    private final PermissionChecker permissionChecker;
    private final Map<String, Tool> tools = new HashMap<>();
    
    @PostConstruct
    public void init() {
        // Register built-in tools with permission checking
        registerTool(new BashTool());
        registerTool(new ReadTool());
        registerTool(new EditTool());
        registerTool(new GrepTool());
        registerTool(new GlobTool());
        registerTool(new WriteTool());
        registerTool(new TaskTool());
        registerTool(new WebSearchTool());
        registerTool(new CodeSearchTool());
        
        log.info("Registered {} tools", tools.size());
    }
    
    public void registerTool(Tool tool) {
        Tool decoratedTool = permissionChecker.withPermissionCheck(tool);
        tools.put(tool.getId(), decoratedTool);
        log.debug("Registered tool: {}", tool.getId());
    }
    
    public Tool getTool(String toolId) {
        return tools.get(toolId);
    }
    
    public Map<String, Tool> getAllTools() {
        return new HashMap<>(tools);
    }
    
    public boolean hasTool(String toolId) {
        return tools.containsKey(toolId);
    }
}