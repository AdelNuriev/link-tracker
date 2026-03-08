package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.client.GitHubClient;
import backend.academy.linktracker.scrapper.client.StackOverflowClient;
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

    public OffsetDateTime checkForUpdates(String url) {
        log.info("Checking for updates: {}", url);

        if (isGitHubUrl(url)) {
            String owner = extractGitHubOwner(url);
            String repo = extractGitHubRepository(url);

            log.info("Extracted - owner: '{}', repo: '{}'", owner, repo);

            if (owner != null && repo != null && !owner.isEmpty() && !repo.isEmpty()) {
                Optional<OffsetDateTime> lastUpdate = gitHubClient.fetchLastUpdate(owner, repo);
                return lastUpdate.orElse(null);
            } else {
                log.warn("Could not extract owner/repo from GitHub URL: {}", url);
                return null;
            }

        } else if (isStackOverflowUrl(url)) {
            Long questionId = extractStackOverflowQuestionId(url);

            if (questionId != null) {
                log.info("Extracted StackOverflow questionId: {}", questionId);
                Optional<OffsetDateTime> lastUpdate = stackOverflowClient.fetchLastUpdate(questionId);
                return lastUpdate.orElse(null);
            } else {
                log.warn("Could not extract questionId from StackOverflow URL: {}", url);
                return null;
            }
        } else {
            log.warn("Unsupported URL type: {}", url);
        }

        return null;
    }

    private boolean isGitHubUrl(String url) {
        return url.startsWith("https://github.com/") || url.startsWith("http://github.com/");
    }

    private boolean isStackOverflowUrl(String url) {
        return url.startsWith("https://stackoverflow.com/") || url.startsWith("http://stackoverflow.com/");
    }

    private String extractGitHubOwner(String url) {
        try {
            url = url.replace(".git", "").replaceAll("/$", "");

            String githubPrefix = "://github.com/";
            int protocolIndex = url.indexOf(githubPrefix);
            if (protocolIndex == -1) {
                githubPrefix = "://www.github.com/";
                protocolIndex = url.indexOf(githubPrefix);
            }

            if (protocolIndex == -1) {
                log.warn("Could not find github.com in URL: {}", url);
                return null;
            }

            int startIndex = protocolIndex + githubPrefix.length();

            int endIndex = url.indexOf('/', startIndex);
            if (endIndex == -1) {
                endIndex = url.length();
            }

            String owner = url.substring(startIndex, endIndex);
            log.debug("Extracted owner: '{}' from URL: {}", owner, url);
            return owner;

        } catch (Exception e) {
            log.error("Error extracting GitHub owner from URL: {}", url, e);
            return null;
        }
    }

    private String extractGitHubRepository(String url) {
        try {
            url = url.replace(".git", "").replaceAll("/$", "");

            String githubPrefix = "://github.com/";
            int protocolIndex = url.indexOf(githubPrefix);
            if (protocolIndex == -1) {
                githubPrefix = "://www.github.com/";
                protocolIndex = url.indexOf(githubPrefix);
            }

            if (protocolIndex == -1) {
                log.warn("Could not find github.com in URL: {}", url);
                return null;
            }

            int startIndex = protocolIndex + githubPrefix.length();

            int ownerEndIndex = url.indexOf('/', startIndex);
            if (ownerEndIndex == -1) {
                log.warn("No repository found in URL: {}", url);
                return null;
            }

            int repoEndIndex = url.indexOf('/', ownerEndIndex + 1);
            if (repoEndIndex == -1) {
                repoEndIndex = url.length();
            }

            String repo = url.substring(ownerEndIndex + 1, repoEndIndex);
            log.debug("Extracted repository: '{}' from URL: {}", repo, url);
            return repo;

        } catch (Exception e) {
            log.error("Error extracting GitHub repository from URL: {}", url, e);
            return null;
        }
    }

    private Long extractStackOverflowQuestionId(String url) {
        try {
            String marker = "/questions/";
            if (!url.contains(marker)) {
                marker = "/q/";
            }

            int start = url.indexOf(marker) + marker.length();
            int end = url.indexOf("/", start);

            String idStr;
            if (end == -1) {
                idStr = url.substring(start);
            } else {
                idStr = url.substring(start, end);
            }

            idStr = idStr.replaceAll("[^0-9].*$", "");

            if (idStr.isEmpty()) {
                log.warn("No question ID found in URL: {}", url);
                return null;
            }

            Long questionId = Long.parseLong(idStr);
            log.debug("Extracted questionId: {} from URL: {}", questionId, url);
            return questionId;

        } catch (Exception e) {
            log.error("Error extracting StackOverflow question ID from URL: {}", url, e);
            return null;
        }
    }
}
