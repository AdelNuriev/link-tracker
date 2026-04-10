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
                return LinkType.UNKNOWN;
            }

            if (host.contains("github.com")) {
                return LinkType.GITHUB;
            } else if (host.contains("stackoverflow.com") || host.contains("stackexchange.com")) {
                return LinkType.STACKOVERFLOW;
            }

            return LinkType.UNKNOWN;

        } catch (URISyntaxException e) {
            log.error("Invalid URI syntax: {}", url, e);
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
                    return ValidationResult.valid(type, owner, repo);
                }
                break;

            case STACKOVERFLOW:
                if (stackOverflowValidator.isValid(url, null)) {
                    Long questionId = extractQuestionId(url);
                    return ValidationResult.valid(type, questionId);
                }
                break;

            case UNKNOWN:
                return ValidationResult.invalid("Неподдерживаемый тип ссылки: " + url);

            case INVALID:
                return ValidationResult.invalid("Некорректный формат URL: " + url);
        }

        return ValidationResult.invalid("Не удалось распознать ссылку: " + url);
    }

    public String extractGitHubOwner(String url) {
        try {
            String path = new URI(url).getPath();
            String[] parts = path.split("/");
            if (parts.length >= 2) {
                return parts[1];
            }
        } catch (Exception e) {
            log.atError()
                    .setMessage("Ошибка в извлечении владельца из GitHub ссылка")
                    .addKeyValue("link", url)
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
                return repo;
            }
        } catch (Exception e) {
            log.atError()
                    .setMessage("Ошибка в извлечении репозитория из GitHub ссылки")
                    .addKeyValue("link", url)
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
                    return Long.parseLong(parts[i + 1]);
                }
            }
        } catch (Exception e) {
            log.atError()
                    .setMessage("Ошибка в извлечении номера вопроса из StackOverflow ссылки")
                    .addKeyValue("link", url)
                    .setCause(e)
                    .log();
        }
        return null;
    }
}
