package ai.opencode.api.controller;

import ai.opencode.core.permission.PermissionException;
import ai.opencode.core.tool.Tool;
import ai.opencode.core.tool.ToolRegistry;
import ai.opencode.core.util.MapUtils;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/experimental/tool")
@RequiredArgsConstructor
public class ToolController {
    
    private final ToolRegistry toolRegistry;
    
    @GetMapping("/ids")
    public ResponseEntity<List<String>> getToolIds() {
        List<String> toolIds = toolRegistry.getAllTools().keySet().stream()
                .sorted()
                .collect(Collectors.toList());
        
        return ResponseEntity.ok(toolIds);
    }
    
    @GetMapping
    public ResponseEntity<List<ToolInfo>> getTools(
            @RequestParam String provider,
            @RequestParam String model) {
        
        List<ToolInfo> tools = toolRegistry.getAllTools().values().stream()
                .map(tool -> new ToolInfo(tool.getId(), tool.getDescription(), tool.getParameters()))
                .collect(Collectors.toList());
        
        return ResponseEntity.ok(tools);
    }
    
    @PostMapping("/execute/{toolId}")
    public ResponseEntity<ToolResult> executeTool(
            @PathVariable String toolId,
            @RequestBody Map<String, Object> parameters,
            @RequestParam(required = false) String sessionId) {
        
        Tool tool = toolRegistry.getTool(toolId);
        if (tool == null) {
            return ResponseEntity.notFound().build();
        }
        
        try {
            Tool.ToolContext context = new Tool.ToolContext();
            context.setSessionId(sessionId);
            context.setMessageId(java.util.UUID.randomUUID().toString());
            context.setAgent("cli");
            
            Tool.ToolResult result = tool.execute(parameters, context);
            
            ToolResult response = new ToolResult();
            response.setTitle(result.getTitle());
            response.setOutput(result.getOutput());
            response.setMetadata(result.getMetadata());
            
            return ResponseEntity.ok(response);
            
        } catch (PermissionException e) {
            return ResponseEntity.status(403)
                    .body(new ToolResult("Permission Denied", e.getMessage(), 
                            MapUtils.of("error", true, "permissionDenied", true)));
        } catch (Tool.ToolExecutionException e) {
            return ResponseEntity.badRequest()
                    .body(new ToolResult("Error", e.getMessage(), MapUtils.of("error", true)));
        } catch (Exception e) {
            log.error("Tool execution failed", e);
            return ResponseEntity.internalServerError()
                    .body(new ToolResult("Error", "Internal server error: " + e.getMessage(), 
                            MapUtils.of("error", true)));
        }
    }
    
    @Data
    public static class ToolInfo {
        private final String id;
        private final String description;
        private final Map<String, Object> parameters;
    }
    
    @Data
    public static class ToolResult {
        private String title;
        private String output;
        private Map<String, Object> metadata;
        
        public ToolResult() {}
        
        public ToolResult(String title, String output, Map<String, Object> metadata) {
            this.title = title;
            this.output = output;
            this.metadata = metadata;
        }
    }
}