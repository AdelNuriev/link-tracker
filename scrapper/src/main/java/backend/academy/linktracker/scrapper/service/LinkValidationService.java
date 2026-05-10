package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.model.LinkType;
import backend.academy.linktracker.scrapper.model.ValidationResult;
import backend.academy.linktracker.scrapper.validation.validator.GitHubUrlValidator;
import backend.academy.linktracker.scrapper.validation.validator.StackOverflowUrlValidator;
import java.net.URI;
import java.net.URISyntaxException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class LinkValidationService {

    private final GitHubUrlValidator gitHubValidator;
    private final StackOverflowUrlValidator stackOverflowValidator;

    public LinkType detectLinkType(String url) {
        try {
            URI uri = new URI(url);
            String host = uri.getHost();

            if (host == null) {
                log.atDebug()
                        .setMessage("Host отсутствует в URL")
                        .addKeyValue("url", url)
                        .log();
                return LinkType.UNKNOWN;
            }

            if (host.contains("github.com")) {
                return LinkType.GITHUB;
            } else if (host.contains("stackoverflow.com") || host.contains("stackexchange.com")) {
                return LinkType.STACKOVERFLOW;
            }

            log.atDebug()
                    .setMessage("Неподдерживаемый хост URL")
                    .addKeyValue("url", url)
                    .addKeyValue("host", host)
                    .log();

            return LinkType.UNKNOWN;
        } catch (URISyntaxException e) {
            log.atError()
                    .setMessage("Невалидный синтаксис URI")
                    .addKeyValue("url", url)
                    .setCause(e)
                    .log();
            return LinkType.INVALID;
        }
    }

    public ValidationResult validateLink(String url) {
        LinkType type = detectLinkType(url);

        switch (type) {
            case GITHUB:
                if (gitHubValidator.isValid(url, null)) {
                    String owner = extractGitHubOwner(url);
                    String repo = extractGitHubRepository(url);
                    if (owner != null && repo != null) {
                        log.atDebug()
                                .setMessage("GitHub ссылка валидна")
                                .addKeyValue("url", url)
                                .addKeyValue("owner", owner)
                                .addKeyValue("repository", repo)
                                .log();
                        return ValidationResult.validGitHub(owner, repo);
                    }
                }
                break;

            case STACKOVERFLOW:
                if (stackOverflowValidator.isValid(url, null)) {
                    Long questionId = extractQuestionId(url);
                    if (questionId != null) {
                        log.atDebug()
                                .setMessage("StackOverflow ссылка валидна")
                                .addKeyValue("url", url)
                                .addKeyValue("questionId", questionId)
                                .log();
                        return ValidationResult.validStackOverflow(questionId);
                    }
                }
                break;

            case UNKNOWN:
                log.atWarn()
                        .setMessage("Неподдерживаемый тип ссылки")
                        .addKeyValue("url", url)
                        .log();
                return ValidationResult.invalid("Неподдерживаемый тип ссылки: " + url);

            case INVALID:
                log.atWarn()
                        .setMessage("Некорректный формат URL")
                        .addKeyValue("url", url)
                        .log();
                return ValidationResult.invalid("Некорректный формат URL: " + url);
        }

        log.atWarn()
                .setMessage("Не удалось распознать ссылку")
                .addKeyValue("url", url)
                .log();
        return ValidationResult.invalid("Не удалось распознать ссылку: " + url);
    }

    public String extractGitHubOwner(String url) {
        try {
            String path = new URI(url).getPath();
            String[] parts = path.split("/");
            if (parts.length >= 2) {
                String owner = parts[1];
                log.atDebug()
                        .setMessage("Извлечен владелец GitHub репозитория")
                        .addKeyValue("url", url)
                        .addKeyValue("owner", owner)
                        .log();
                return owner;
            }
        } catch (Exception e) {
            log.atError()
                    .setMessage("Ошибка при извлечении владельца из GitHub ссылки")
                    .addKeyValue("url", url)
                    .setCause(e)
                    .log();
        }
        return null;
    }

    public String extractGitHubRepository(String url) {
        try {
            String path = new URI(url).getPath();
            String[] parts = path.split("/");
            if (parts.length >= 3) {
                String repo = parts[2];
                if (repo.endsWith(".git")) {
                    repo = repo.substring(0, repo.length() - 4);
                }
                log.atDebug()
                        .setMessage("Извлечено название GitHub репозитория")
                        .addKeyValue("url", url)
                        .addKeyValue("repository", repo)
                        .log();
                return repo;
            }
        } catch (Exception e) {
            log.atError()
                    .setMessage("Ошибка при извлечении названия репозитория из GitHub ссылки")
                    .addKeyValue("url", url)
                    .setCause(e)
                    .log();
        }
        return null;
    }

    public Long extractQuestionId(String url) {
        try {
            String path = new URI(url).getPath();
            String[] parts = path.split("/");
            for (int i = 0; i < parts.length - 1; i++) {
                if ("questions".equals(parts[i])) {
                    Long questionId = Long.parseLong(parts[i + 1]);
                    log.atDebug()
                            .setMessage("Извлечен ID вопроса StackOverflow")
                            .addKeyValue("url", url)
                            .addKeyValue("questionId", questionId)
                            .log();
                    return questionId;
                }
            }
        } catch (Exception e) {
            log.atError()
                    .setMessage("Ошибка при извлечении ID вопроса из StackOverflow ссылки")
                    .addKeyValue("url", url)
                    .setCause(e)
                    .log();
        }
        return null;
    }
}
