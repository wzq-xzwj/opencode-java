package ai.opencode.api.controller;

import ai.opencode.core.util.MapUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/global")
@RequiredArgsConstructor
public class GlobalController {
    
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(MapUtils.of(
            "healthy", true,
            "version", "1.0.0"
        ));
    }
    
    @GetMapping("/event")
    public ResponseEntity<String> events() {
        // SSE endpoint for global events
        return ResponseEntity.ok()
                .header("Content-Type", "text/event-stream")
                .body("data: {\"payload\": {\"type\": \"server.connected\", \"properties\": {}}}\n\n");
    }
}