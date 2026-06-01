package backend.academy.linktracker.ai.processor;

import backend.academy.linktracker.ai.model.GroupedUpdate;
import backend.academy.linktracker.ai.model.ProcessedLinkUpdate;
import backend.academy.linktracker.ai.model.RawLinkUpdate;
import backend.academy.linktracker.ai.properties.AiAgentProperties;
import backend.academy.linktracker.ai.properties.AiAgentProperties.Priority;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class GroupingProcessor {

    private final AiAgentProperties properties;
    private final Map<Long, GroupedUpdate> groupedUpdates = new ConcurrentHashMap<>();

    public void addUpdate(RawLinkUpdate update, Priority priority) {
        for (Long chatId : update.getTgChatIds()) {
            GroupedUpdate grouped = groupedUpdates.computeIfAbsent(chatId, id ->
                    GroupedUpdate.builder()
                            .chatId(id)
                            .updates(new java.util.ArrayList<>())
                            .maxPriority(Priority.LOW)
                            .lastUpdateTime(System.currentTimeMillis())
                            .build()
            );
            grouped.addUpdate(update, priority);

            log.atDebug()
                    .setMessage("Обновление добавлено в группу")
                    .addKeyValue("chatId", chatId)
                    .addKeyValue("groupId", update.getId())
                    .addKeyValue("currentMaxPriority", grouped.getMaxPriority())
                    .log();
        }
    }

    public List<ProcessedLinkUpdate> flushExpiredGroups() {
        List<ProcessedLinkUpdate> result = new java.util.ArrayList<>();
        long now = System.currentTimeMillis();
        long windowMs = properties.getGrouping().getWindowMs();

        List<Long> expiredKeys = new java.util.ArrayList<>();

        for (Map.Entry<Long, GroupedUpdate> entry : groupedUpdates.entrySet()) {
            GroupedUpdate grouped = entry.getValue();
            if (grouped.isExpired(windowMs)) {
                ProcessedLinkUpdate processed = grouped.toProcessedUpdate(
                        grouped.getUpdates().getFirst().getEventType(),
                        System.currentTimeMillis()
                );
                result.add(processed);
                expiredKeys.add(entry.getKey());

                log.atDebug()
                        .setMessage("Группа отправлена по истечению окна")
                        .addKeyValue("chatId", entry.getKey())
                        .addKeyValue("updatesCount", grouped.getUpdates().size())
                        .addKeyValue("priority", grouped.getMaxPriority())
                        .log();
            }
        }

        for (Long key : expiredKeys) {
            groupedUpdates.remove(key);
        }

        return result;
    }

    public List<ProcessedLinkUpdate> flushAll() {
        List<ProcessedLinkUpdate> result = new java.util.ArrayList<>();

        for (Map.Entry<Long, GroupedUpdate> entry : groupedUpdates.entrySet()) {
            GroupedUpdate grouped = entry.getValue();
            ProcessedLinkUpdate processed = grouped.toProcessedUpdate(
                    grouped.getUpdates().getFirst().getEventType(),
                    System.currentTimeMillis()
            );
            result.add(processed);

            log.atDebug()
                    .setMessage("Группа отправлена при принудительном сбросе")
                    .addKeyValue("chatId", entry.getKey())
                    .addKeyValue("updatesCount", grouped.getUpdates().size())
                    .addKeyValue("priority", grouped.getMaxPriority())
                    .log();
        }

        groupedUpdates.clear();
        return result;
    }
}
