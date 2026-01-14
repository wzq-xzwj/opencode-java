package ai.opencode.core.session.service;

import ai.opencode.core.session.model.Session;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
public class SessionService {
    
    private final Map<String, Session> sessions = new ConcurrentHashMap<>();
    private final Map<String, List<Message>> sessionMessages = new ConcurrentHashMap<>();
    
    public Session createSession(String title, String directory) {
        String sessionId = UUID.randomUUID().toString();
        String slug = sessionId.substring(0, 8);
        
        Session session = Session.builder()
                .id(sessionId)
                .slug(slug)
                .projectId(UUID.randomUUID().toString())
                .directory(directory != null ? directory : System.getProperty("user.dir"))
                .title(title != null ? title : "New session - " + Instant.now().toString())
                .version("1.0.0")
                .time(Session.Time.builder()
                        .created(System.currentTimeMillis())
                        .updated(System.currentTimeMillis())
                        .build())
                .build();
        
        sessions.put(sessionId, session);
        sessionMessages.put(sessionId, new ArrayList<>());
        
        log.info("Created session: {}", sessionId);
        return session;
    }
    
    public Optional<Session> getSession(String sessionId) {
        return Optional.ofNullable(sessions.get(sessionId));
    }
    
    public List<Session> listSessions() {
        return new ArrayList<>(sessions.values());
    }
    
    public boolean deleteSession(String sessionId) {
        boolean removed = sessions.remove(sessionId) != null;
        sessionMessages.remove(sessionId);
        return removed;
    }
    
    public Message addMessage(String sessionId, Message message) {
        message.setId(UUID.randomUUID().toString());
        message.setSessionId(sessionId);
        message.setTimestamp(System.currentTimeMillis());
        
        sessionMessages.computeIfAbsent(sessionId, k -> new ArrayList<>()).add(message);
        
        // Update session timestamp
        Session session = sessions.get(sessionId);
        if (session != null) {
            session.getTime().setUpdated(System.currentTimeMillis());
        }
        
        return message;
    }
    
    public List<Message> getMessages(String sessionId) {
        return new ArrayList<>(sessionMessages.getOrDefault(sessionId, Collections.emptyList()));
    }
    
    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class Message {
        private String id;
        private String sessionId;
        private String role; // "user" or "assistant"
        private String content;
        private String agent;
        private Map<String, Object> metadata;
        private Long timestamp;
    }
}