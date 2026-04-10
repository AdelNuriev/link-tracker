package backend.academy.linktracker.scrapper.client;

import backend.academy.linktracker.scrapper.dto.api.GitHubRepositoryResponse;
import backend.academy.linktracker.scrapper.exceptions.github.GitHubApiClientException;
import backend.academy.linktracker.scrapper.exceptions.github.GitHubApiServerException;
import backend.academy.linktracker.scrapper.exceptions.github.GitHubRepositoryNotFoundException;
import backend.academy.linktracker.scrapper.exceptions.github.UpdateFetchingRepositoryException;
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
                        log.atWarn()
                                .setMessage("GitHub репозиторий не найден")
                                .addKeyValue("repository", repository)
                                .addKeyValue("owner", owner)
                                .log();
                        throw new GitHubRepositoryNotFoundException(
                                resp.getHeaders(),
                                resp.getBody().readAllBytes(),
                                resp.getHeaders().getAcceptCharset().getFirst());
                    })
                    .onStatus(status -> status.is4xxClientError() && status != HttpStatus.NOT_FOUND, (req, resp) -> {
                        log.atError()
                                .setMessage("GitHub API ошибка клиента")
                                .addKeyValue("repository", repository)
                                .addKeyValue("owner", owner)
                                .addKeyValue("status", resp.getStatusCode())
                                .log();
                        throw new GitHubApiClientException(
                                resp.getStatusCode(),
                                resp.getHeaders(),
                                resp.getBody().readAllBytes(),
                                resp.getHeaders().getAcceptCharset().getFirst());
                    })
                    .onStatus(HttpStatusCode::is5xxServerError, (req, resp) -> {
                        log.atError()
                                .setMessage("GitHub API ошибка сервера")
                                .addKeyValue("repository", repository)
                                .addKeyValue("owner", owner)
                                .addKeyValue("status", resp.getStatusCode())
                                .log();
                        throw new GitHubApiServerException(
                                resp.getStatusCode(),
                                resp.getHeaders(),
                                resp.getBody().readAllBytes(),
                                resp.getHeaders().getAcceptCharset().getFirst());
                    })
                    .body(GitHubRepositoryResponse.class);

            if (response != null && response.updatedAt() != null) {
                log.atDebug()
                        .setMessage("Получено последнее обновление репозитория")
                        .addKeyValue("repository", repository)
                        .addKeyValue("owner", owner)
                        .addKeyValue("updatedAt", response.updatedAt())
                        .log();
                return Optional.of(response.updatedAt());
            }
        } catch (GitHubRepositoryNotFoundException | GitHubApiClientException e) {
            throw e;
        } catch (Exception e) {
            log.atError()
                    .setMessage("Ошибка в получении обновления репозитория")
                    .addKeyValue("repository", repository)
                    .addKeyValue("owner", owner)
                    .setCause(e)
                    .log();
            throw new UpdateFetchingRepositoryException(e);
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
                        log.atWarn()
                                .setMessage("Репозиторий или владелец не найден")
                                .addKeyValue("repository", repository)
                                .addKeyValue("owner", owner)
                                .log();
                        throw new GitHubRepositoryNotFoundException(
                                resp.getHeaders(),
                                resp.getBody().readAllBytes(),
                                resp.getHeaders().getAcceptCharset().getFirst());
                    })
                    .toBodilessEntity();

            return true;
        } catch (GitHubRepositoryNotFoundException e) {
            return false;
        } catch (Exception e) {
            log.atError()
                    .setMessage("Ошибка в проверке GitHub репозитория")
                    .addKeyValue("repository", repository)
                    .addKeyValue("owner", owner)
                    .setCause(e)
                    .log();
            return false;
        }
    }
}
