package backend.academy.linktracker.ai.processor;

import backend.academy.linktracker.ai.properties.AiAgentProperties;
import backend.academy.linktracker.ai.model.RawLinkUpdate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class FilterProcessor {

    private final AiAgentProperties properties;

    public boolean shouldProcess(RawLinkUpdate update) {
        if (update == null) {
            log.atWarn()
                    .setMessage("Обновление равно null")
                    .log();
            return false;
        }

        if (update.getDescription() == null || update.getDescription().isEmpty()) {
            log.atWarn()
                    .setMessage("Обновление с пустым описанием")
                    .addKeyValue("id", update.getId())
                    .log();
            return false;
        }

        if (checkAuthorExcluded(update.getAuthor())) {
            log.atDebug()
                    .setMessage("Обновление отфильтровано по автору")
                    .addKeyValue("id", update.getId())
                    .addKeyValue("author", update.getAuthor())
                    .log();
            return false;
        }

        if (checkStopWords(update.getDescription())) {
            log.atDebug()
                    .setMessage("Обновление отфильтровано по стоп-словам")
                    .addKeyValue("id", update.getId())
                    .log();
            return false;
        }

        if (checkMinLength(update.getDescription())) {
            log.atDebug()
                    .setMessage("Обновление отфильтровано по минимальной длине")
                    .addKeyValue("id", update.getId())
                    .addKeyValue("minLength", properties.getFiltering().getMinLength())
                    .addKeyValue("actualLength", update.getDescription().length())
                    .log();
            return false;
        }

        log.atDebug()
                .setMessage("Обновление прошло фильтрацию")
                .addKeyValue("id", update.getId())
                .log();

        return true;
    }

    private boolean checkAuthorExcluded(String author) {
        if (author == null || author.isEmpty()) {
            return false;
        }
        return properties.getFiltering().getExcludedAuthors().contains(author);
    }

    private boolean checkStopWords(String text) {
        String lowerText = text.toLowerCase();
        return properties.getFiltering().getStopWords().stream()
                .anyMatch(stopWord -> lowerText.contains(stopWord.toLowerCase()));
    }

    private boolean checkMinLength(String text) {
        return text.length() < properties.getFiltering().getMinLength();
    }
}
