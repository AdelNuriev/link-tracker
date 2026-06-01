package backend.academy.linktracker.ai.model;

import backend.academy.linktracker.ai.properties.AiAgentProperties.Priority;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GroupedUpdate {
    private Long chatId;
    private List<RawLinkUpdate> updates = new ArrayList<>();
    private Priority maxPriority = Priority.LOW;
    private long lastUpdateTime;

    public void addUpdate(RawLinkUpdate update, Priority priority) {
        updates.add(update);
        maxPriority = Priority.max(maxPriority, priority);
        lastUpdateTime = System.currentTimeMillis();
    }

    public boolean isExpired(long windowMs) {
        return System.currentTimeMillis() - lastUpdateTime > windowMs;
    }

    public String buildGroupedDescription() {
        if (updates.isEmpty()) {
            return "";
        }
        if (updates.size() == 1) {
            return updates.getFirst().getDescription();
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < updates.size(); i++) {
            RawLinkUpdate update = updates.get(i);
            sb.append(i + 1)
                    .append(". ")
                    .append(update.getDescription())
                    .append("\n");
        }
        return sb.toString();
    }

    public ProcessedLinkUpdate toProcessedUpdate(String eventType, Long createdAt) {
        return ProcessedLinkUpdate.builder()
                .id(updates.getFirst().getId())
                .url(updates.getFirst().getUrl())
                .description(buildGroupedDescription())
                .tgChatIds(List.of(chatId))
                .eventType(eventType)
                .createdAt(createdAt)
                .priority(maxPriority.name())
                .build();
    }
}
