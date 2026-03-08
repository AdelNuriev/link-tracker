package backend.academy.linktracker.scrapper.client;

import backend.academy.linktracker.scrapper.dto.api.GitHubRepositoryResponse;
import backend.academy.linktracker.scrapper.properties.GithubProperties;
import java.time.OffsetDateTime;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.client.RestClient;

@Slf4j
@RequiredArgsConstructor
public class GitHubClient {

    private final RestClient restClient;
    private final GithubProperties properties;

    public Optional<OffsetDateTime> fetchLastUpdate(String owner, String repository) {
        try {
            GitHubRepositoryResponse response = restClient
                    .get()
                    .uri("/repos/{owner}/{repo}", owner, repository)
                    .header(HttpHeaders.AUTHORIZATION, "token " + properties.getToken())
                    .header(HttpHeaders.ACCEPT, "application/vnd.github.v3+json")
                    .retrieve()
                    .onStatus(status -> status == HttpStatus.NOT_FOUND, (req, resp) -> {
                        log.warn("GitHub repository not found: {}/{}", owner, repository);
                    })
                    .onStatus(status -> status.is4xxClientError() && status != HttpStatus.NOT_FOUND, (req, resp) -> {
                        log.error("GitHub API client error for {}/{}: {}", owner, repository, resp.getStatusCode());
                    })
                    .onStatus(HttpStatusCode::is5xxServerError, (req, resp) -> {
                        log.error("GitHub API server error for {}/{}: {}", owner, repository, resp.getStatusCode());
                    })
                    .body(GitHubRepositoryResponse.class);

            if (response != null && response.updatedAt() != null) {
                log.debug("Fetched last update for {}/{}: {}", owner, repository, response.updatedAt());
                return Optional.of(response.updatedAt());
            }
        } catch (Exception e) {
            log.error("Error fetching from GitHub for {}/{}", owner, repository, e);
        }

        return Optional.empty();
    }

    public boolean isRepositoryExist(String owner, String repository) {
        try {
            restClient
                    .get()
                    .uri("/repos/{owner}/{repo}", owner, repository)
                    .header(HttpHeaders.AUTHORIZATION, "token " + properties.getToken())
                    .header(HttpHeaders.ACCEPT, "application/vnd.github.v3+json")
                    .retrieve()
                    .onStatus(status -> status == HttpStatus.NOT_FOUND, (req, resp) -> {
                        throw new RuntimeException("NOT_FOUND");
                    })
                    .toBodilessEntity();

            return true;
        } catch (RuntimeException e) {
            if (e.getMessage().equals("NOT_FOUND")) {
                return false;
            }
            log.error("Error checking GitHub repository {}/{}", owner, repository, e);
            return false;
        }
    }
}
