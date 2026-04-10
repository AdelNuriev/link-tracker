package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.client.GitHubClient;
import backend.academy.linktracker.scrapper.client.StackOverflowClient;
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

    public OffsetDateTime checkForUpdates(String url) {
        log.atDebug()
                .setMessage("Проверка на обновления ссылки")
                .addKeyValue("link", url)
                .log();

        ValidationResult validationResult = validationService.validateLink(url);

        if (!validationResult.isValid()) {
            log.atWarn()
                    .setMessage("Сбой в валидации ссылки")
                    .addKeyValue("errorMessage", validationResult.getErrorMessage())
                    .log();
            return null;
        }

        if (validationResult.isGitHub()) {
            String owner = validationResult.getOwner();
            String repo = validationResult.getRepository();

            if (owner == null || repo == null) {
                owner = validationService.extractGitHubOwner(url);
                repo = validationService.extractGitHubRepository(url);
            }

            log.atInfo()
                    .setMessage("Получено из GitHub - ")
                    .addKeyValue("owner", owner)
                    .addKeyValue("repository", repo)
                    .log();

            if (owner != null && repo != null) {
                Optional<OffsetDateTime> lastUpdate = gitHubClient.fetchLastUpdate(owner, repo);
                return lastUpdate.orElse(null);
            } else {
                log.atWarn()
                        .setMessage("Не удалось вытащить владельца или репозитория из ссылки GitHub")
                        .addKeyValue("link", url)
                        .log();
                return null;
            }

        } else if (validationResult.isStackOverflow()) {
            Long questionId = validationResult.getQuestionId();

            if (questionId == null) {
                questionId = validationService.extractQuestionId(url);
            }

            if (questionId != null) {
                log.atInfo()
                        .setMessage("Получено из StackOverflow - ")
                        .addKeyValue("questionId", questionId)
                        .log();
                Optional<OffsetDateTime> lastUpdate = stackOverflowClient.fetchLastUpdate(questionId);
                return lastUpdate.orElse(null);
            } else {
                log.atWarn()
                        .setMessage("Не удалось вытащить владельца или репозитория из ссылки StackOverflow")
                        .addKeyValue("link", url)
                        .log();
                return null;
            }
        } else {
            log.atWarn()
                    .setMessage("Неподдерживаемая ссылка")
                    .addKeyValue("link", url)
                    .log();
        }

        return null;
    }

    public boolean doesLinkExists(String url) {
        ValidationResult result = validationService.validateLink(url);

        if (!result.isValid()) {
            return false;
        }

        if (result.isGitHub()) {
            String owner = result.getOwner() != null ? result.getOwner() : validationService.extractGitHubOwner(url);
            String repository = result.getRepository() != null
                    ? result.getRepository()
                    : validationService.extractGitHubRepository(url);

            if (owner != null && repository != null) {
                return gitHubClient.isRepositoryExist(owner, repository);
            }

        } else if (result.isStackOverflow()) {
            Long questionId =
                    result.getQuestionId() != null ? result.getQuestionId() : validationService.extractQuestionId(url);

            if (questionId != null) {
                return stackOverflowClient.isQuestionExist(questionId);
            }
        }

        return false;
    }
}
