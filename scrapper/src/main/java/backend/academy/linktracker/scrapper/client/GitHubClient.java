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
                        log.atWarn()
                            .setMessage("GitHub репозиторий для пользователя не найден")
                            .addKeyValue("repository", repository)
                            .addKeyValue("owner", owner)
                            .log();
                    })
                    .onStatus(status -> status.is4xxClientError() && status != HttpStatus.NOT_FOUND, (req, resp) -> {
                        log.atError()
                            .setMessage("GitHub API на стороне клиента произошла ошибка" +
                                " для владельца и репозитория со статусным кодом")
                            .addKeyValue("repository", repository)
                            .addKeyValue("owner", owner)
                            .addKeyValue("status", resp.getStatusCode())
                            .log();
                    })
                    .onStatus(HttpStatusCode::is5xxServerError, (req, resp) -> {
                        log.atError()
                            .setMessage("GitHub API на стороне сервера произошла ошибка" +
                                " для владельца и репозитория со статусным кодом")
                            .addKeyValue("repository", repository)
                            .addKeyValue("owner", owner)
                            .addKeyValue("status", resp.getStatusCode())
                            .log();
                    })
                    .body(GitHubRepositoryResponse.class);

            if (response != null && response.updatedAt() != null) {
                log.atDebug()
                    .setMessage("Получена последнее обновление репозитория со владельцом. " +
                        "Время зафиксировано")
                    .addKeyValue("repository", repository)
                    .addKeyValue("owner", owner)
                    .addKeyValue("updatedAt", response.updatedAt())
                    .log();
                return Optional.of(response.updatedAt());
            }
        } catch (Exception e) {
            log.atError()
                .setMessage("Ошибка в получении обновления по репозиторию со владельцом")
                .addKeyValue("repository", repository)
                .addKeyValue("owner", owner)
                .setCause(e)
                .log();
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
                    log.atError()
                        .setMessage("Репозиторий или владелец не найден")
                        .addKeyValue("repository", repository)
                        .addKeyValue("owner", owner)
                        .addKeyValue("status", resp.getStatusCode())
                        .log();
                })
                .toBodilessEntity();

            return true;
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
