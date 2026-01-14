package ai.opencode.core.permission;

import ai.opencode.core.config.OpenCodeConfig;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class PermissionService {
    
    private final OpenCodeConfig config;
    
    /**
     * Permission actions
     */
    public enum Action {
        ALLOW,
        DENY,
        ASK
    }
    
    /**
     * Permission rule
     */
    @Data
    public static class Rule {
        private String permission;  // tool ID or permission category
        private String pattern;     // pattern to match (supports wildcard *)
        private Action action;
        
        public Rule(String permission, String pattern, Action action) {
            this.permission = permission;
            this.pattern = pattern;
            this.action = action;
        }
    }
    
    /**
     * Evaluate permission for a specific tool/action
     */
    public Action evaluate(String permission, String target) {
        return evaluate(permission, target, getRules());
    }
    
    /**
     * Evaluate permission with custom rules
     */
    public Action evaluate(String permission, String target, List<Rule> rules) {
        // Sort rules by specificity (more specific patterns first)
        List<Rule> sortedRules = new ArrayList<>(rules);
        sortedRules.sort((a, b) -> {
            // Count wildcards - fewer wildcards = more specific
            int aWildcards = countWildcards(a.getPattern());
            int bWildcards = countWildcards(b.getPattern());
            if (aWildcards != bWildcards) {
                return Integer.compare(aWildcards, bWildcards);
            }
            // If same wildcard count, longer pattern = more specific
            return Integer.compare(b.getPattern().length(), a.getPattern().length());
        });
        
        // Check each rule
        for (Rule rule : sortedRules) {
            if (!rule.getPermission().equals(permission) && !rule.getPermission().equals("*")) {
                continue;
            }
            
            if (matchesPattern(target, rule.getPattern())) {
                log.debug("Permission match: {} -> {} with pattern {} = {}", 
                         permission, target, rule.getPattern(), rule.getAction());
                return rule.getAction();
            }
        }
        
        // Default action if no rule matches
        return Action.ASK;
    }
    
    /**
     * Check if target matches pattern (supports wildcard *)
     */
    private boolean matchesPattern(String target, String pattern) {
        if ("*".equals(pattern)) {
            return true;
        }
        
        // Convert wildcard pattern to regex
        String regex = pattern
                .replace(".", "\\.")
                .replace("*", ".*");
        
        return Pattern.matches(regex, target);
    }
    
    /**
     * Count wildcards in pattern
     */
    private int countWildcards(String pattern) {
        int count = 0;
        for (char c : pattern.toCharArray()) {
            if (c == '*') {
                count++;
            }
        }
        return count;
    }
    
    /**
     * Get rules from configuration
     */
    public List<Rule> getRules() {
        List<Rule> rules = new ArrayList<>();
        
        // Convert config permissions to rules
        Map<String, Object> permissions = config.getPermissions();
        if (permissions != null) {
            addRulesFromMap(permissions, rules);
        }
        
        // Add agent-specific permissions
        Map<String, OpenCodeConfig.AgentConfig> agents = config.getAgents();
        if (agents != null) {
            for (Map.Entry<String, OpenCodeConfig.AgentConfig> entry : agents.entrySet()) {
                String agentId = entry.getKey();
                OpenCodeConfig.AgentConfig agent = entry.getValue();
                
                if (agent.getPermission() != null) {
                    for (Map.Entry<String, Object> permEntry : agent.getPermission().entrySet()) {
                        String pattern = permEntry.getKey();
                        Object value = permEntry.getValue();
                        
                        Action action = parseAction(value);
                        if (action != null) {
                            rules.add(new Rule("*", pattern, action));
                        }
                    }
                }
            }
        }
        
        return rules;
    }
    
    /**
     * Recursively add rules from nested permission map
     */
    private void addRulesFromMap(Map<String, Object> map, List<Rule> rules) {
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();
            
            if (value instanceof Map) {
                // Nested permission category
                @SuppressWarnings("unchecked")
                Map<String, Object> nestedMap = (Map<String, Object>) value;
                addRulesFromMap(nestedMap, rules);
            } else {
                // Permission rule
                Action action = parseAction(value);
                if (action != null) {
                    // Determine permission category from key structure
                    // For now, treat top-level keys as permission categories
                    rules.add(new Rule(key, "*", action));
                }
            }
        }
    }
    
    /**
     * Parse action from config value
     */
    private Action parseAction(Object value) {
        if (value instanceof String) {
            String str = ((String) value).toLowerCase();
            switch (str) {
                case "allow":
                    return Action.ALLOW;
                case "deny":
                    return Action.DENY;
                case "ask":
                    return Action.ASK;
                default:
                    return null;
            }
        }
        return null;
    }
    
    /**
     * Check if tool execution is allowed
     */
    public boolean isAllowed(String toolId, String target) {
        Action action = evaluate("tool", toolId);
        return action == Action.ALLOW;
    }
    
    /**
     * Check if agent can use tool
     */
    public boolean canAgentUseTool(String agentId, String toolId) {
        // First check agent-specific permissions
        Action agentAction = evaluate("agent." + agentId, toolId);
        if (agentAction != Action.ASK) {
            return agentAction == Action.ALLOW;
        }
        
        // Fall back to global tool permissions
        return isAllowed(toolId, toolId);
    }
    
    /**
     * Check if path is readable (for read tool)
     */
    public boolean canReadPath(String path) {
        Action action = evaluate("read", path);
        return action == Action.ALLOW;
    }
}