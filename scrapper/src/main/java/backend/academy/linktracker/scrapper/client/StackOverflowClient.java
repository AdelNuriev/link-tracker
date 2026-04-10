package backend.academy.linktracker.scrapper.client;

import backend.academy.linktracker.scrapper.dto.api.StackOverflowQuestionResponse;
import backend.academy.linktracker.scrapper.exceptions.stackoverflow.StackOverflowClientException;
import backend.academy.linktracker.scrapper.exceptions.stackoverflow.StackOverflowQuestionNotFoundException;
import backend.academy.linktracker.scrapper.exceptions.stackoverflow.StackOverflowServerException;
import backend.academy.linktracker.scrapper.exceptions.stackoverflow.UpdateFetchingQuestionException;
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
                        throw new StackOverflowQuestionNotFoundException(
                                resp.getHeaders(),
                                resp.getBody().readAllBytes(),
                                resp.getHeaders().getAcceptCharset().getFirst());
                    })
                    .onStatus(status -> status.is4xxClientError() && status != HttpStatus.NOT_FOUND, (req, resp) -> {
                        log.atError()
                                .setMessage("StackOverflow API ошибка клиента")
                                .addKeyValue("questionId", questionId)
                                .addKeyValue("status", resp.getStatusCode())
                                .log();
                        throw new StackOverflowClientException(
                                resp.getStatusCode(),
                                resp.getHeaders(),
                                resp.getBody().readAllBytes(),
                                resp.getHeaders().getAcceptCharset().getFirst());
                    })
                    .onStatus(HttpStatusCode::is5xxServerError, (req, resp) -> {
                        log.atError()
                                .setMessage("StackOverflow API ошибка сервера")
                                .addKeyValue("questionId", questionId)
                                .addKeyValue("status", resp.getStatusCode())
                                .log();
                        throw new StackOverflowServerException(
                                resp.getStatusCode(),
                                resp.getHeaders(),
                                resp.getBody().readAllBytes(),
                                resp.getHeaders().getAcceptCharset().getFirst());
                    })
                    .body(StackOverflowQuestionResponse.class);

            if (response != null
                    && response.items() != null
                    && !response.items().isEmpty()) {
                OffsetDateTime lastActivity = response.items().getFirst().lastActivityDate();
                log.atDebug()
                        .setMessage("Получено последнее обновление вопроса")
                        .addKeyValue("questionId", questionId)
                        .addKeyValue("lastActivity", lastActivity)
                        .log();
                return Optional.ofNullable(lastActivity);
            }
        } catch (StackOverflowQuestionNotFoundException | StackOverflowClientException e) {
            throw e;
        } catch (Exception e) {
            log.atError()
                    .setMessage("Ошибка в получении обновления вопроса")
                    .addKeyValue("questionId", questionId)
                    .setCause(e)
                    .log();
            throw new UpdateFetchingQuestionException(e);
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
                                .setMessage("Вопросы не найдены")
                                .addKeyValue("questionId", questionId)
                                .addKeyValue("status", resp.getStatusCode())
                                .log();
                        throw new StackOverflowQuestionNotFoundException(
                                resp.getHeaders(),
                                resp.getBody().readAllBytes(),
                                resp.getHeaders().getAcceptCharset().getFirst());
                    })
                    .toBodilessEntity();

            return true;
        } catch (StackOverflowQuestionNotFoundException e) {
            return false;
        } catch (Exception e) {
            log.atError()
                    .setMessage("Ошибка в проверке вопроса StackOverflow")
                    .addKeyValue("questionId", questionId)
                    .setCause(e)
                    .log();
            return false;
        }
    }
}
