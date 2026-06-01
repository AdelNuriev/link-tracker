package backend.academy.linktracker.ai.processor;

import backend.academy.linktracker.ai.properties.AiAgentProperties;
import backend.academy.linktracker.ai.properties.AiAgentProperties.Priority;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PrioritizationProcessor {

    private final AiAgentProperties properties;

    public Priority determinePriority(String text) {
        if (text == null || text.isEmpty()) {
            log.atDebug()
                    .setMessage("Пустой текст, приоритет MEDIUM")
                    .log();
            return Priority.MEDIUM;
        }

        String lowerText = text.toLowerCase();

        for (String keyword : properties.getPrioritization().getHighKeywords()) {
            if (lowerText.contains(keyword.toLowerCase())) {
                log.atDebug()
                        .setMessage("Определен HIGH приоритет")
                        .addKeyValue("keyword", keyword)
                        .log();
                return Priority.HIGH;
            }
        }

        for (String keyword : properties.getPrioritization().getLowKeywords()) {
            if (lowerText.contains(keyword.toLowerCase())) {
                log.atDebug()
                        .setMessage("Определен LOW приоритет")
                        .addKeyValue("keyword", keyword)
                        .log();
                return Priority.LOW;
            }
        }

        log.atDebug()
                .setMessage("Определен MEDIUM приоритет (нет ключевых слов)")
                .log();
        return Priority.MEDIUM;
    }
}
