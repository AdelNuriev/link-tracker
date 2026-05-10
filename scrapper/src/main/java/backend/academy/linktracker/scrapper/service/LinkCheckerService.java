package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.client.GitHubClient;
import backend.academy.linktracker.scrapper.client.StackOverflowClient;
import backend.academy.linktracker.scrapper.dto.api.GitHubEventDetails;
import backend.academy.linktracker.scrapper.dto.api.StackOverflowEventDetails;
import backend.academy.linktracker.scrapper.model.ValidationResult;
import java.time.OffsetDateTime;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class LinkCheckerService {

    private final GitHubClient gitHubClient;
    private final StackOverflowClient stackOverflowClient;
    private final LinkValidationService validationService;

    public CheckResult checkForUpdates(String url) {
        log.atDebug()
                .setMessage("Проверка обновлений для ссылки")
                .addKeyValue("url", url)
                .log();

        ValidationResult validation = validationService.validateLink(url);
        if (!validation.isValid()) {
            log.atWarn()
                    .setMessage("Невалидная ссылка")
                    .addKeyValue("url", url)
                    .addKeyValue("error", validation.getErrorMessage())
                    .log();
            return null;
        }

        if (validation.isGitHub()) {
            String owner =
                    validation.getOwner() != null ? validation.getOwner() : validationService.extractGitHubOwner(url);
            String repo = validation.getRepository() != null
                    ? validation.getRepository()
                    : validationService.extractGitHubRepository(url);

            if (owner != null && repo != null) {
                Optional<OffsetDateTime> lastUpdate = gitHubClient.fetchLastUpdate(owner, repo);
                Optional<GitHubEventDetails> lastEvent = gitHubClient.fetchLastEvent(owner, repo);

                if (lastUpdate.isPresent()) {
                    log.atDebug()
                            .setMessage("Обновление GitHub получено")
                            .addKeyValue("url", url)
                            .addKeyValue("lastUpdate", lastUpdate.get())
                            .log();
                    return new CheckResult(lastUpdate.get(), lastEvent.orElse(null));
                }
            } else {
                log.atWarn()
                        .setMessage("Не удалось извлечь владельца или репозиторий из GitHub ссылки")
                        .addKeyValue("url", url)
                        .log();
            }

        } else if (validation.isStackOverflow()) {
            Long questionId = validation.getQuestionId() != null
                    ? validation.getQuestionId()
                    : validationService.extractQuestionId(url);

            if (questionId != null) {
                Optional<OffsetDateTime> lastUpdate = stackOverflowClient.fetchLastUpdate(questionId);
                Optional<StackOverflowEventDetails> lastEvent = stackOverflowClient.fetchLastActivity(questionId);

                if (lastUpdate.isPresent()) {
                    log.atDebug()
                            .setMessage("Обновление StackOverflow получено")
                            .addKeyValue("url", url)
                            .addKeyValue("lastUpdate", lastUpdate.get())
                            .log();
                    return new CheckResult(lastUpdate.get(), lastEvent.orElse(null));
                }
            } else {
                log.atWarn()
                        .setMessage("Не удалось извлечь ID вопроса из StackOverflow ссылки")
                        .addKeyValue("url", url)
                        .log();
            }
        }

        return null;
    }

    public boolean doesLinkExist(String url) {
        ValidationResult result = validationService.validateLink(url);
        if (!result.isValid()) {
            return false;
        }

        if (result.isGitHub()) {
            String owner = result.getOwner() != null ? result.getOwner() : validationService.extractGitHubOwner(url);
            String repo = result.getRepository() != null
                    ? result.getRepository()
                    : validationService.extractGitHubRepository(url);
            return owner != null && repo != null && gitHubClient.isRepositoryExist(owner, repo);
        } else if (result.isStackOverflow()) {
            Long questionId =
                    result.getQuestionId() != null ? result.getQuestionId() : validationService.extractQuestionId(url);
            return questionId != null && stackOverflowClient.isQuestionExist(questionId);
        }

        return false;
    }

    public record CheckResult(OffsetDateTime lastUpdateTime, Object eventDetails) {}
}
