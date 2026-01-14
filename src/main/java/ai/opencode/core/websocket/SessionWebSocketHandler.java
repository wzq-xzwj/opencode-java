package ai.opencode.core.websocket;

import ai.opencode.core.session.service.SessionService;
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
public class SessionWebSocketHandler extends TextWebSocketHandler {
    
    private final SessionService sessionService;
    private final ObjectMapper objectMapper;
    
    private final Map<String, WebSocketSession> sessions = new ConcurrentHashMap<>();
    
    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        String sessionId = extractSessionId(session);
        sessions.put(sessionId, session);
        log.info("WebSocket connection established for session: {}", sessionId);
    }
    
    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        String sessionId = extractSessionId(session);
        sessions.remove(sessionId);
        log.info("WebSocket connection closed for session: {}, status: {}", sessionId, status);
    }
    
    @Override
    public void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String sessionId = extractSessionId(session);
        String payload = message.getPayload();
        
        log.debug("Received WebSocket message for session {}: {}", sessionId, payload);
        
        try {
            // Parse incoming message
            Map<String, Object> request = objectMapper.readValue(payload, Map.class);
            String type = (String) request.get("type");
            
            switch (type) {
                case "session.create":
                    handleSessionCreate(session, request);
                    break;
                case "session.message":
                    handleSessionMessage(session, request);
                    break;
                case "session.close":
                    handleSessionClose(session, request);
                    break;
                default:
                    sendError(session, "Unknown message type: " + type);
            }
        } catch (Exception e) {
            log.error("Error handling WebSocket message", e);
            sendError(session, "Error processing message: " + e.getMessage());
        }
    }
    
    private void handleSessionCreate(WebSocketSession session, Map<String, Object> request) throws IOException {
        String title = (String) request.get("title");
        String directory = (String) request.get("directory");
        
        if (title == null) {
            title = "New Session";
        }
        if (directory == null) {
            directory = System.getProperty("user.dir");
        }
        
        ai.opencode.core.session.model.Session createdSession = sessionService.createSession(title, directory);
        String sessionId = createdSession.getId();
        
        Map<String, Object> response = MapUtils.of(
            "type", "session.created",
            "sessionId", sessionId,
            "timestamp", System.currentTimeMillis()
        );
        
        sendMessage(session, response);
    }
    
    private void handleSessionMessage(WebSocketSession session, Map<String, Object> request) throws IOException {
        String sessionId = (String) request.get("sessionId");
        String message = (String) request.get("message");
        
        if (sessionId == null || message == null) {
            sendError(session, "Missing sessionId or message");
            return;
        }
        
        // TODO: Process message through AI and tools
        // For now, just echo back
        Map<String, Object> response = MapUtils.of(
            "type", "session.message.response",
            "sessionId", sessionId,
            "message", "Echo: " + message,
            "timestamp", System.currentTimeMillis()
        );
        
        sendMessage(session, response);
    }
    
    private void handleSessionClose(WebSocketSession session, Map<String, Object> request) throws IOException {
        String sessionId = (String) request.get("sessionId");
        
        if (sessionId != null) {
            sessionService.deleteSession(sessionId);
        }
        
        Map<String, Object> response = MapUtils.of(
            "type", "session.closed",
            "sessionId", sessionId,
            "timestamp", System.currentTimeMillis()
        );
        
        sendMessage(session, response);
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
    
    private String extractSessionId(WebSocketSession session) {
        return session.getId();
    }
    
    /**
     * Send message to specific session
     */
    public void sendToSession(String sessionId, Map<String, Object> message) {
        WebSocketSession wsSession = sessions.get(sessionId);
        if (wsSession != null && wsSession.isOpen()) {
            try {
                sendMessage(wsSession, message);
            } catch (IOException e) {
                log.error("Failed to send WebSocket message to session {}", sessionId, e);
            }
        }
    }
}