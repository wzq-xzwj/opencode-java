package ai.opencode.core.session.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Session {
    private String id;
    private String slug;
    private String projectId;
    private String directory;
    private String parentId;
    private Summary summary;
    private Share share;
    private String title;
    private String version;
    private Time time;
    private Map<String, Object> permission;
    private Revert revert;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Summary {
        private Integer additions;
        private Integer deletions;
        private Integer files;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Share {
        private String url;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Time {
        private Long created;
        private Long updated;
        private Long compacting;
        private Long archived;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Revert {
        private String messageId;
        private String partId;
        private String snapshot;
        private String diff;
    }
}