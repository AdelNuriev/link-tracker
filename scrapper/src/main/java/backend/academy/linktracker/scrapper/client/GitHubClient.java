package backend.academy.linktracker.scrapper.client;

import backend.academy.linktracker.scrapper.dto.api.*;
import backend.academy.linktracker.scrapper.exceptions.github.*;
import backend.academy.linktracker.scrapper.properties.GithubProperties;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.Optional;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.client.RestClient;

@Slf4j
@RequiredArgsConstructor
public class GitHubClient {

    @Qualifier("githubRestClient")
    private final RestClient restClient;

    private final GithubProperties properties;

    public Optional<OffsetDateTime> fetchLastUpdate(String owner, String repository) {
        try {
            log.atDebug()
                    .setMessage("Запрос последнего обновления репозитория GitHub")
                    .addKeyValue("owner", owner)
                    .addKeyValue("repository", repository)
                    .log();

            GitHubRepositoryResponse response = restClient
                    .get()
                    .uri("/repos/{owner}/{repo}", owner, repository)
                    .header(HttpHeaders.AUTHORIZATION, "token " + properties.getToken())
                    .header(HttpHeaders.ACCEPT, "application/vnd.github.v3+json")
                    .retrieve()
                    .onStatus(status -> status == HttpStatus.NOT_FOUND, (req, res) -> {
                        log.atWarn()
                                .setMessage("GitHub репозиторий не найден")
                                .addKeyValue("owner", owner)
                                .addKeyValue("repository", repository)
                                .log();
                        throw new GitHubRepositoryNotFoundException(
                                res.getHeaders(),
                                res.getBody().readAllBytes(),
                                res.getHeaders().getAcceptCharset().getFirst());
                    })
                    .onStatus(status -> status.is4xxClientError() && status != HttpStatus.NOT_FOUND, (req, res) -> {
                        log.atError()
                                .setMessage("Ошибка клиента GitHub API")
                                .addKeyValue("status", res.getStatusCode())
                                .addKeyValue("owner", owner)
                                .addKeyValue("repository", repository)
                                .log();
                        throw new GitHubApiClientException(
                                res.getStatusCode(),
                                res.getHeaders(),
                                res.getBody().readAllBytes(),
                                res.getHeaders().getAcceptCharset().getFirst());
                    })
                    .onStatus(HttpStatusCode::is5xxServerError, (req, res) -> {
                        log.atError()
                                .setMessage("Ошибка сервера GitHub API")
                                .addKeyValue("status", res.getStatusCode())
                                .addKeyValue("owner", owner)
                                .addKeyValue("repository", repository)
                                .log();
                        throw new GitHubApiServerException(
                                res.getStatusCode(),
                                res.getHeaders(),
                                res.getBody().readAllBytes(),
                                res.getHeaders().getAcceptCharset().getFirst());
                    })
                    .body(GitHubRepositoryResponse.class);

            if (response != null && response.updatedAt() != null) {
                log.atDebug()
                        .setMessage("Последнее обновление репозитория получено")
                        .addKeyValue("owner", owner)
                        .addKeyValue("repository", repository)
                        .addKeyValue("updatedAt", response.updatedAt())
                        .log();
                return Optional.of(response.updatedAt());
            }
        } catch (GitHubRepositoryNotFoundException | GitHubApiClientException e) {
            throw e;
        } catch (Exception e) {
            log.atError()
                    .setMessage("Ошибка при получении обновления репозитория")
                    .addKeyValue("owner", owner)
                    .addKeyValue("repository", repository)
                    .setCause(e)
                    .log();
            throw new UpdateFetchingRepositoryException(e);
        }

        return Optional.empty();
    }

    public Optional<GitHubEventDetails> fetchLastEvent(String owner, String repository) {
        try {
            log.atDebug()
                    .setMessage("Запрос последнего события репозитория GitHub")
                    .addKeyValue("owner", owner)
                    .addKeyValue("repository", repository)
                    .log();

            GitHubIssueResponse[] issuesResponse = restClient
                    .get()
                    .uri(
                            "/repos/{owner}/{repo}/issues?state=all&sort=updated&direction=desc&per_page=1",
                            owner,
                            repository)
                    .header(HttpHeaders.AUTHORIZATION, "token " + properties.getToken())
                    .header(HttpHeaders.ACCEPT, "application/vnd.github.v3+json")
                    .retrieve()
                    .body(GitHubIssueResponse[].class);

            GitHubPullRequestResponse[] prsResponse = restClient
                    .get()
                    .uri(
                            "/repos/{owner}/{repo}/pulls?state=all&sort=updated&direction=desc&per_page=1",
                            owner,
                            repository)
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

            Optional<GitHubEventDetails> result = Stream.of(latestIssue, latestPr)
                    .filter(Optional::isPresent)
                    .map(Optional::get)
                    .max(Comparator.comparing(GitHubEventDetails::createdAt));

            result.ifPresent(gitHubEventDetails -> log.atDebug()
                    .setMessage("Последнее событие репозитория получено")
                    .addKeyValue("owner", owner)
                    .addKeyValue("repository", repository)
                    .addKeyValue("eventType", gitHubEventDetails.eventType())
                    .log());

            return result;
        } catch (Exception e) {
            log.atError()
                    .setMessage("Ошибка при получении последнего события репозитория")
                    .addKeyValue("owner", owner)
                    .addKeyValue("repository", repository)
                    .setCause(e)
                    .log();
            return Optional.empty();
        }
    }

    public boolean isRepositoryExist(String owner, String repository) {
        try {
            log.atDebug()
                    .setMessage("Проверка существования репозитория GitHub")
                    .addKeyValue("owner", owner)
                    .addKeyValue("repository", repository)
                    .log();

            restClient
                    .get()
                    .uri("/repos/{owner}/{repo}", owner, repository)
                    .header(HttpHeaders.AUTHORIZATION, "token " + properties.getToken())
                    .header(HttpHeaders.ACCEPT, "application/vnd.github.v3+json")
                    .retrieve()
                    .onStatus(status -> status == HttpStatus.NOT_FOUND, (req, res) -> {
                        log.atDebug()
                                .setMessage("Репозиторий GitHub не существует")
                                .addKeyValue("owner", owner)
                                .addKeyValue("repository", repository)
                                .log();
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
            log.atError()
                    .setMessage("Ошибка при проверке существования репозитория GitHub")
                    .addKeyValue("owner", owner)
                    .addKeyValue("repository", repository)
                    .setCause(e)
                    .log();
            return false;
        }
    }
}
