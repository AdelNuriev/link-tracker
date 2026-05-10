package backend.academy.linktracker.scrapper.client;

import backend.academy.linktracker.scrapper.dto.api.*;
import backend.academy.linktracker.scrapper.exceptions.stackoverflow.*;
import backend.academy.linktracker.scrapper.properties.StackOverflowProperties;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.Optional;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.client.RestClient;

@Slf4j
@RequiredArgsConstructor
public class StackOverflowClient {

    @Qualifier("stackOverflowRestClient")
    private final RestClient restClient;

    private final StackOverflowProperties properties;

    public Optional<OffsetDateTime> fetchLastUpdate(Long questionId) {
        try {
            log.atDebug()
                    .setMessage("Запрос последнего обновления вопроса StackOverflow")
                    .addKeyValue("questionId", questionId)
                    .log();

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
                    .onStatus(status -> status == HttpStatus.NOT_FOUND, (req, res) -> {
                        log.atError()
                                .setMessage("Вопрос StackOverflow не найден")
                                .addKeyValue("questionId", questionId)
                                .log();
                        throw new StackOverflowQuestionNotFoundException(
                                res.getHeaders(),
                                res.getBody().readAllBytes(),
                                res.getHeaders().getAcceptCharset().getFirst());
                    })
                    .onStatus(status -> status.is4xxClientError() && status != HttpStatus.NOT_FOUND, (req, res) -> {
                        log.atError()
                                .setMessage("Ошибка клиента StackOverflow API")
                                .addKeyValue("status", res.getStatusCode())
                                .addKeyValue("questionId", questionId)
                                .log();
                        throw new StackOverflowClientException(
                                res.getStatusCode(),
                                res.getHeaders(),
                                res.getBody().readAllBytes(),
                                res.getHeaders().getAcceptCharset().getFirst());
                    })
                    .onStatus(HttpStatusCode::is5xxServerError, (req, res) -> {
                        log.atError()
                                .setMessage("Ошибка сервера StackOverflow API")
                                .addKeyValue("status", res.getStatusCode())
                                .addKeyValue("questionId", questionId)
                                .log();
                        throw new StackOverflowServerException(
                                res.getStatusCode(),
                                res.getHeaders(),
                                res.getBody().readAllBytes(),
                                res.getHeaders().getAcceptCharset().getFirst());
                    })
                    .body(StackOverflowQuestionResponse.class);

            if (response != null
                    && response.items() != null
                    && !response.items().isEmpty()) {
                OffsetDateTime lastActivity = response.items().getFirst().lastActivityDate();
                log.atDebug()
                        .setMessage("Последнее обновление вопроса получено")
                        .addKeyValue("questionId", questionId)
                        .addKeyValue("lastActivity", lastActivity)
                        .log();
                return Optional.ofNullable(lastActivity);
            }
        } catch (StackOverflowQuestionNotFoundException | StackOverflowClientException e) {
            throw e;
        } catch (Exception e) {
            log.atError()
                    .setMessage("Ошибка при получении обновления вопроса")
                    .addKeyValue("questionId", questionId)
                    .setCause(e)
                    .log();
            throw new UpdateFetchingQuestionException(e);
        }

        return Optional.empty();
    }

    public Optional<StackOverflowEventDetails> fetchLastActivity(Long questionId) {
        try {
            log.atDebug()
                    .setMessage("Запрос последней активности вопроса StackOverflow")
                    .addKeyValue("questionId", questionId)
                    .log();

            StackOverflowAnswerResponse answersResponse = restClient
                    .get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/questions/{ids}/answers")
                            .queryParam("order", "desc")
                            .queryParam("sort", "creation")
                            .queryParam("site", "stackoverflow")
                            .queryParam("filter", "withbody")
                            .queryParam("key", properties.getKey())
                            .queryParam("access_token", properties.getAccessToken())
                            .build(questionId))
                    .retrieve()
                    .body(StackOverflowAnswerResponse.class);

            StackOverflowCommentResponse commentsResponse = restClient
                    .get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/questions/{ids}/comments")
                            .queryParam("order", "desc")
                            .queryParam("sort", "creation")
                            .queryParam("site", "stackoverflow")
                            .queryParam("filter", "withbody")
                            .queryParam("key", properties.getKey())
                            .queryParam("access_token", properties.getAccessToken())
                            .build(questionId))
                    .retrieve()
                    .body(StackOverflowCommentResponse.class);

            Optional<StackOverflowEventDetails> latestAnswer = Optional.ofNullable(answersResponse)
                    .filter(res -> res.items() != null && !res.items().isEmpty())
                    .map(res -> res.items().getFirst())
                    .map(answer -> new StackOverflowEventDetails(
                            answer.questionTitle(),
                            answer.body() != null && answer.body().length() > 200
                                    ? answer.body().substring(0, 200) + "..."
                                    : answer.body(),
                            answer.owner().displayName(),
                            answer.creationDate()));

            Optional<StackOverflowEventDetails> latestComment = Optional.ofNullable(commentsResponse)
                    .filter(res -> res.items() != null && !res.items().isEmpty())
                    .map(res -> res.items().getFirst())
                    .map(comment -> new StackOverflowEventDetails(
                            comment.questionTitle(),
                            comment.body() != null && comment.body().length() > 300
                                    ? comment.body().substring(0, 300) + "..."
                                    : comment.body(),
                            comment.owner().displayName(),
                            comment.creationDate()));

            Optional<StackOverflowEventDetails> result = Stream.of(latestAnswer, latestComment)
                    .filter(Optional::isPresent)
                    .map(Optional::get)
                    .max(Comparator.comparing(StackOverflowEventDetails::creationDate));

            result.ifPresent(stackOverflowEventDetails -> log.atDebug()
                    .setMessage("Последняя активность вопроса получена")
                    .addKeyValue("questionId", questionId)
                    .addKeyValue("user", stackOverflowEventDetails.userDisplayName())
                    .log());

            return result;
        } catch (Exception e) {
            log.atError()
                    .setMessage("Ошибка при получении последней активности вопроса")
                    .addKeyValue("questionId", questionId)
                    .setCause(e)
                    .log();
            return Optional.empty();
        }
    }

    public boolean isQuestionExist(Long questionId) {
        try {
            log.atDebug()
                    .setMessage("Проверка существования вопроса StackOverflow")
                    .addKeyValue("questionId", questionId)
                    .log();

            restClient
                    .get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/questions/{ids}")
                            .queryParam("site", "stackoverflow")
                            .queryParam("key", properties.getKey())
                            .queryParam("access_token", properties.getAccessToken())
                            .build(questionId))
                    .retrieve()
                    .onStatus(status -> status == HttpStatus.NOT_FOUND, (req, res) -> {
                        log.atDebug()
                                .setMessage("Вопрос StackOverflow не существует")
                                .addKeyValue("questionId", questionId)
                                .log();
                        throw new StackOverflowQuestionNotFoundException(
                                res.getHeaders(),
                                res.getBody().readAllBytes(),
                                res.getHeaders().getAcceptCharset().getFirst());
                    })
                    .toBodilessEntity();

            return true;
        } catch (StackOverflowQuestionNotFoundException e) {
            return false;
        } catch (Exception e) {
            log.atError()
                    .setMessage("Ошибка при проверке существования вопроса StackOverflow")
                    .addKeyValue("questionId", questionId)
                    .setCause(e)
                    .log();
            return false;
        }
    }
}
