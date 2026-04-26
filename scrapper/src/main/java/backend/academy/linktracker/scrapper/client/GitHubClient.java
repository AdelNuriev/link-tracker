package backend.academy.linktracker.scrapper.client;

import backend.academy.linktracker.scrapper.dto.api.GitHubRepositoryResponse;
import backend.academy.linktracker.scrapper.dto.api.GitHubEventDetails;
import backend.academy.linktracker.scrapper.exceptions.github.GitHubApiClientException;
import backend.academy.linktracker.scrapper.exceptions.github.GitHubApiServerException;
import backend.academy.linktracker.scrapper.exceptions.github.GitHubRepositoryNotFoundException;
import backend.academy.linktracker.scrapper.exceptions.github.UpdateFetchingRepositoryException;
import backend.academy.linktracker.scrapper.properties.GithubProperties;
import java.time.OffsetDateTime;
import java.util.Comparator;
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
                .onStatus(status -> status == HttpStatus.NOT_FOUND, (req, res) -> {
                    log.warn("GitHub репозиторий не найден: {}/{}", owner, repository);
                    throw new GitHubRepositoryNotFoundException(
                        res.getHeaders(),
                        res.getBody().readAllBytes(),
                        res.getHeaders().getAcceptCharset().getFirst());
                })
                .onStatus(status -> status.is4xxClientError() && status != HttpStatus.NOT_FOUND, (req, res) -> {
                    log.error("Ошибка клиента GitHub API: статус {}", res.getStatusCode());
                    throw new GitHubApiClientException(
                        res.getStatusCode(),
                        res.getHeaders(),
                        res.getBody().readAllBytes(),
                        res.getHeaders().getAcceptCharset().getFirst());
                })
                .onStatus(HttpStatusCode::is5xxServerError, (req, res) -> {
                    log.error("Ошибка сервера GitHub API: статус {}", res.getStatusCode());
                    throw new GitHubApiServerException(
                        res.getStatusCode(),
                        res.getHeaders(),
                        res.getBody().readAllBytes(),
                        res.getHeaders().getAcceptCharset().getFirst());
                })
                .body(GitHubRepositoryResponse.class);

            if (response != null && response.updatedAt() != null) {
                log.debug("Получено последнее обновление репозитория {}/{}: {}",
                    owner, repository, response.updatedAt());
                return Optional.of(response.updatedAt());
            }
        } catch (GitHubRepositoryNotFoundException | GitHubApiClientException e) {
            throw e;
        } catch (Exception e) {
            log.error("Ошибка при получении обновления репозитория {}/{}", owner, repository, e);
            throw new UpdateFetchingRepositoryException(e);
        }
        return Optional.empty();
    }

    public Optional<GitHubEventDetails> fetchLastEvent(String owner, String repository) {
        try {
            var issuesResponse = restClient
                .get()
                .uri("/repos/{owner}/{repo}/issues?state=all&sort=updated&direction=desc&per_page=1",
                    owner, repository)
                .header(HttpHeaders.AUTHORIZATION, "token " + properties.getToken())
                .header(HttpHeaders.ACCEPT, "application/vnd.github.v3+json")
                .retrieve()
                .body(GitHubIssueResponse[].class);

            var prsResponse = restClient
                .get()
                .uri("/repos/{owner}/{repo}/pulls?state=all&sort=updated&direction=desc&per_page=1",
                    owner, repository)
                .header(HttpHeaders.AUTHORIZATION, "token " + properties.getToken())
                .header(HttpHeaders.ACCEPT, "application/vnd.github.v3+json")
                .retrieve()
                .body(GitHubPullRequestResponse[].class);

            Optional<GitHubEventDetails> latestIssue = Optional.ofNullable(issuesResponse)
                .filter(arr -> arr.length > 0)
                .map(arr -> arr[0])
                .map(issue -> new GitHubEventDetails(
                    "issue",
                    issue.title(),
                    issue.user().login(),
                    issue.updatedAt(),
                    issue.body() != null && issue.body().length() > 200
                        ? issue.body().substring(0, 200) + "..."
                        : issue.body()));

            Optional<GitHubEventDetails> latestPr = Optional.ofNullable(prsResponse)
                .filter(arr -> arr.length > 0)
                .map(arr -> arr[0])
                .map(pr -> new GitHubEventDetails(
                    "pull_request",
                    pr.title(),
                    pr.user().login(),
                    pr.updatedAt(),
                    pr.body() != null && pr.body().length() > 200
                        ? pr.body().substring(0, 200) + "..."
                        : pr.body()));

            return Stream.of(latestIssue, latestPr)
                .filter(Optional::isPresent)
                .map(Optional::get)
                .max(Comparator.comparing(GitHubEventDetails::createdAt));
        } catch (Exception e) {
            log.error("Ошибка при получении последнего события для репозитория {}/{}", owner, repository, e);
            return Optional.empty();
        }
    }

    public boolean isRepositoryExist(String owner, String repository) {
        try {
            restClient
                .get()
                .uri("/repos/{owner}/{repo}", owner, repository)
                .header(HttpHeaders.AUTHORIZATION, "token " + properties.getToken())
                .header(HttpHeaders.ACCEPT, "application/vnd.github.v3+json")
                .retrieve()
                .onStatus(status -> status == HttpStatus.NOT_FOUND, (req, res) -> {
                    throw new GitHubRepositoryNotFoundException(
                        res.getHeaders(),
                        res.getBody().readAllBytes(),
                        res.getHeaders().getAcceptCharset().getFirst());
                })
                .toBodilessEntity();
            return true;
        } catch (GitHubRepositoryNotFoundException e) {
            return false;
        } catch (Exception e) {
            log.error("Ошибка при проверке существования репозитория {}/{}", owner, repository, e);
            return false;
        }
    }
}
