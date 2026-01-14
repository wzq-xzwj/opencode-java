package ai.opencode.api.controller;

import ai.opencode.core.session.model.Session;
import ai.opencode.core.session.service.SessionService;
import ai.opencode.core.util.MapUtils;
import com.fasterxml.jackson.annotation.JsonProperty;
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
@RequestMapping("/session")
@RequiredArgsConstructor
public class SessionController {
    
    private final SessionService sessionService;
    
    @GetMapping
    public ResponseEntity<List<Session>> listSessions(
            @RequestParam(required = false) Long start,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Integer limit) {
        
        List<Session> sessions = sessionService.listSessions();
        
        // Simple filtering (for demo)
        List<Session> filtered = sessions.stream()
                .filter(session -> start == null || session.getTime().getUpdated() >= start)
                .filter(session -> search == null || session.getTitle().toLowerCase().contains(search.toLowerCase()))
                .limit(limit != null ? limit : sessions.size())
                .collect(Collectors.toList());
        
        return ResponseEntity.ok(filtered);
    }
    
    @PostMapping
    public ResponseEntity<Session> createSession(@RequestBody(required = false) CreateSessionRequest request) {
        String title = request != null && request.getTitle() != null ? request.getTitle() : null;
        String directory = request != null && request.getDirectory() != null ? request.getDirectory() : null;
        
        Session session = sessionService.createSession(title, directory);
        return ResponseEntity.ok(session);
    }
    
    @GetMapping("/{sessionId}")
    public ResponseEntity<Session> getSession(@PathVariable String sessionId) {
        return sessionService.getSession(sessionId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
    
    @DeleteMapping("/{sessionId}")
    public ResponseEntity<Boolean> deleteSession(@PathVariable String sessionId) {
        boolean deleted = sessionService.deleteSession(sessionId);
        return ResponseEntity.ok(deleted);
    }
    
    @GetMapping("/{sessionId}/message")
    public ResponseEntity<List<SessionService.Message>> getMessages(
            @PathVariable String sessionId,
            @RequestParam(required = false) Integer limit) {
        
        List<SessionService.Message> messages = sessionService.getMessages(sessionId);
        if (limit != null && limit < messages.size()) {
            messages = messages.subList(messages.size() - limit, messages.size());
        }
        
        return ResponseEntity.ok(messages);
    }
    
    @PostMapping("/{sessionId}/message")
    public ResponseEntity<SessionService.Message> sendMessage(
            @PathVariable String sessionId,
            @RequestBody SendMessageRequest request) {
        
        if (!sessionService.getSession(sessionId).isPresent()) {
            return ResponseEntity.notFound().build();
        }
        
        SessionService.Message message = SessionService.Message.builder()
                .role("user")
                .content(request.getContent())
                .agent(request.getAgent())
                .metadata(request.getMetadata())
                .build();
        
        SessionService.Message saved = sessionService.addMessage(sessionId, message);
        
        // In a real implementation, this would trigger AI processing
        // For now, just echo back
        SessionService.Message response = SessionService.Message.builder()
                .role("assistant")
                .content("Echo: " + request.getContent())
                .agent(request.getAgent())
                .metadata(MapUtils.of("echo", true))
                .build();
        
        sessionService.addMessage(sessionId, response);
        
        return ResponseEntity.ok(saved);
    }
    
    @Data
    public static class CreateSessionRequest {
        private String title;
        private String directory;
    }
    
    @Data
    public static class SendMessageRequest {
        private String content;
        private String agent;
        private Map<String, Object> metadata;
    }
}