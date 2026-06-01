package backend.academy.linktracker.ai.model;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProcessedLinkUpdate {
    private Long id;
    private String url;
    private String description;
    private List<Long> tgChatIds;
    private String eventType;
    private Long createdAt;
    private String priority;
}
