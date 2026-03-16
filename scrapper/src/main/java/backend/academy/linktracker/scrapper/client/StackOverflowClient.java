package backend.academy.linktracker.scrapper.client;

import backend.academy.linktracker.scrapper.dto.api.StackOverflowQuestionResponse;
import backend.academy.linktracker.scrapper.properties.StackOverflowProperties;
import java.time.OffsetDateTime;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.client.RestClient;

@Slf4j
@RequiredArgsConstructor
public class StackOverflowClient {

    private final RestClient restClient;
    private final StackOverflowProperties properties;

    public Optional<OffsetDateTime> fetchLastUpdate(Long questionId) {
        try {
            StackOverflowQuestionResponse response = restClient
                    .get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/questions/{ids}")
                            .queryParam("order", "desc")
                            .queryParam("sort", "activity")
                            .queryParam("site", "stackoverflow")
                            .queryParam("key", properties.getKey())
                            .queryParam("access_token", properties.getAccessToken())
                            .build(questionId))
                    .retrieve()
                    .onStatus(status -> status == HttpStatus.NOT_FOUND, (req, resp) -> {
                        log.atError()
                            .setMessage("Вопрос не найден")
                            .addKeyValue("questionId", questionId)
                            .log();
                    })
                    .onStatus(status -> status.is4xxClientError() && status != HttpStatus.NOT_FOUND, (req, resp) -> {
                        log.atError()
                            .setMessage("StackOverflow API на стороне клиента произошла ошибка" +
                                " для вопроса со статусным кодом")
                            .addKeyValue("questionId", questionId)
                            .addKeyValue("status", resp.getStatusCode())
                            .log();
                    })
                    .onStatus(HttpStatusCode::is5xxServerError, (req, resp) -> {
                        log.atError()
                            .setMessage("StackOverflow API на стороне сервера произошла ошибка" +
                                " для вопроса со статусным кодом")
                            .addKeyValue("questionId", questionId)
                            .addKeyValue("status", resp.getStatusCode())
                            .log();
                    })
                    .body(StackOverflowQuestionResponse.class);

            if (response != null
                    && response.items() != null
                    && !response.items().isEmpty()) {
                OffsetDateTime lastActivity = response.items().getFirst().lastActivityDate();
                log.atDebug()
                    .setMessage("Получена последнее обновление вопроса. " +
                        "Время зафиксировано")
                    .addKeyValue("questionId", questionId)
                    .addKeyValue("lastActivity", lastActivity)
                    .log();
                return Optional.ofNullable(lastActivity);
            }
        } catch (Exception e) {
            log.atError()
                .setMessage("Ошибка в получении обновления вопроса")
                .addKeyValue("questionId", questionId)
                .setCause(e)
                .log();
        }

        return Optional.empty();
    }

    public boolean isQuestionExist(Long questionId) {
        try {
            restClient
                    .get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/questions/{ids}")
                            .queryParam("site", "stackoverflow")
                            .queryParam("key", properties.getKey())
                            .queryParam("access_token", properties.getAccessToken())
                            .build(questionId))
                    .retrieve()
                    .onStatus(status -> status == HttpStatus.NOT_FOUND, (req, resp) -> {
                        log.atError()
                            .setMessage("Вопрос не найден со статусом")
                            .addKeyValue("questionId", questionId)
                            .addKeyValue("status", resp.getStatusCode())
                            .log();
                    })
                    .toBodilessEntity();

            return true;
        } catch (RuntimeException e) {
            log.atError()
                .setMessage("Ошибка в проверке вопроса StackOverflow")
                .addKeyValue("questionId", questionId)
                .setCause(e)
                .log();
            return false;
        }
    }
}
