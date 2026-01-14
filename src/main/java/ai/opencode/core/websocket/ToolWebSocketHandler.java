package ai.opencode.core.websocket;

import ai.opencode.core.tool.Tool;
import ai.opencode.core.tool.ToolRegistry;
import ai.opencode.core.util.MapUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class ToolWebSocketHandler extends TextWebSocketHandler {
    
    private final ToolRegistry toolRegistry;
    private final ObjectMapper objectMapper;
    
    private final Map<String, WebSocketSession> sessions = new ConcurrentHashMap<>();
    
    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        String connectionId = session.getId();
        sessions.put(connectionId, session);
        log.info("Tool WebSocket connection established: {}", connectionId);
    }
    
    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        String connectionId = session.getId();
        sessions.remove(connectionId);
        log.info("Tool WebSocket connection closed: {}, status: {}", connectionId, status);
    }
    
    @Override
    public void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String connectionId = session.getId();
        String payload = message.getPayload();
        
        log.debug("Received tool WebSocket message from {}: {}", connectionId, payload);
        
        try {
            Map<String, Object> request = objectMapper.readValue(payload, Map.class);
            String type = (String) request.get("type");
            
            switch (type) {
                case "tool.execute":
                    handleToolExecute(session, request);
                    break;
                case "tool.stream":
                    handleToolStream(session, request);
                    break;
                default:
                    sendError(session, "Unknown message type: " + type);
            }
        } catch (Exception e) {
            log.error("Error handling tool WebSocket message", e);
            sendError(session, "Error processing message: " + e.getMessage());
        }
    }
    
    private void handleToolExecute(WebSocketSession session, Map<String, Object> request) throws IOException {
        String toolId = (String) request.get("toolId");
        @SuppressWarnings("unchecked")
        Map<String, Object> parameters = (Map<String, Object>) request.get("parameters");
        String sessionId = (String) request.get("sessionId");
        String messageId = (String) request.get("messageId");
        String agent = (String) request.get("agent");
        
        if (toolId == null) {
            sendError(session, "Missing toolId");
            return;
        }
        
        Tool tool = toolRegistry.getTool(toolId);
        if (tool == null) {
            sendError(session, "Tool not found: " + toolId);
            return;
        }
        
        // Create tool context
        Tool.ToolContext context = new Tool.ToolContext();
        context.setSessionId(sessionId);
        context.setMessageId(messageId != null ? messageId : java.util.UUID.randomUUID().toString());
        context.setAgent(agent != null ? agent : "websocket");
        context.setCallId(java.util.UUID.randomUUID().toString());
        
        // Send start message
        sendMessage(session, MapUtils.of(
            "type", "tool.execution.start",
            "toolId", toolId,
            "callId", context.getCallId(),
            "timestamp", System.currentTimeMillis()
        ));
        
        try {
            // Execute tool
            Tool.ToolResult result = tool.execute(parameters, context);
            
            // Send result
            sendMessage(session, MapUtils.of(
                "type", "tool.execution.result",
                "toolId", toolId,
                "callId", context.getCallId(),
                "title", result.getTitle(),
                "output", result.getOutput(),
                "metadata", result.getMetadata(),
                "timestamp", System.currentTimeMillis()
            ));
            
        } catch (Tool.ToolExecutionException e) {
            sendMessage(session, MapUtils.of(
                "type", "tool.execution.error",
                "toolId", toolId,
                "callId", context.getCallId(),
                "error", e.getMessage(),
                "timestamp", System.currentTimeMillis()
            ));
        } catch (Exception e) {
            log.error("Tool execution failed", e);
            sendMessage(session, MapUtils.of(
                "type", "tool.execution.error",
                "toolId", toolId,
                "callId", context.getCallId(),
                "error", "Internal error: " + e.getMessage(),
                "timestamp", System.currentTimeMillis()
            ));
        }
    }
    
    private void handleToolStream(WebSocketSession session, Map<String, Object> request) throws IOException {
        // For tools that support streaming output
        String toolId = (String) request.get("toolId");
        
        sendMessage(session, MapUtils.of(
            "type", "tool.stream.start",
            "toolId", toolId,
            "timestamp", System.currentTimeMillis()
        ));
        
        // TODO: Implement streaming tool execution
        // This would involve executing the tool and sending chunks of output
        
        sendMessage(session, MapUtils.of(
            "type", "tool.stream.chunk",
            "toolId", toolId,
            "chunk", "Streaming not yet implemented for tool: " + toolId,
            "timestamp", System.currentTimeMillis()
        ));
        
        sendMessage(session, MapUtils.of(
            "type", "tool.stream.end",
            "toolId", toolId,
            "timestamp", System.currentTimeMillis()
        ));
    }
    
    private void sendMessage(WebSocketSession session, Map<String, Object> message) throws IOException {
        String json = objectMapper.writeValueAsString(message);
        session.sendMessage(new TextMessage(json));
    }
    
    private void sendError(WebSocketSession session, String error) throws IOException {
        Map<String, Object> response = MapUtils.of(
            "type", "error",
            "error", error,
            "timestamp", System.currentTimeMillis()
        );
        
        sendMessage(session, response);
    }
}