package backend.academy.linktracker.scrapper.client;

import backend.academy.linktracker.scrapper.dto.api.StackOverflowQuestionResponse;
import backend.academy.linktracker.scrapper.dto.api.StackOverflowEventDetails;
import backend.academy.linktracker.scrapper.exceptions.stackoverflow.StackOverflowClientException;
import backend.academy.linktracker.scrapper.exceptions.stackoverflow.StackOverflowQuestionNotFoundException;
import backend.academy.linktracker.scrapper.exceptions.stackoverflow.StackOverflowServerException;
import backend.academy.linktracker.scrapper.exceptions.stackoverflow.UpdateFetchingQuestionException;
import backend.academy.linktracker.scrapper.properties.StackOverflowProperties;
import java.time.OffsetDateTime;
import java.util.Comparator;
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
                .onStatus(status -> status == HttpStatus.NOT_FOUND, (req, res) -> {
                    log.error("Вопрос {} не найден", questionId);
                    throw new StackOverflowQuestionNotFoundException(
                        res.getHeaders(),
                        res.getBody().readAllBytes(),
                        res.getHeaders().getAcceptCharset().getFirst());
                })
                .onStatus(status -> status.is4xxClientError() && status != HttpStatus.NOT_FOUND, (req, res) -> {
                    log.error("Ошибка клиента StackOverflow API: статус {}", res.getStatusCode());
                    throw new StackOverflowClientException(
                        res.getStatusCode(),
                        res.getHeaders(),
                        res.getBody().readAllBytes(),
                        res.getHeaders().getAcceptCharset().getFirst());
                })
                .onStatus(HttpStatusCode::is5xxServerError, (req, res) -> {
                    log.error("Ошибка сервера StackOverflow API: статус {}", res.getStatusCode());
                    throw new StackOverflowServerException(
                        res.getStatusCode(),
                        res.getHeaders(),
                        res.getBody().readAllBytes(),
                        res.getHeaders().getAcceptCharset().getFirst());
                })
                .body(StackOverflowQuestionResponse.class);

            if (response != null && response.items() != null && !response.items().isEmpty()) {
                OffsetDateTime lastActivity = response.items().getFirst().lastActivityDate();
                log.debug("Получено последнее обновление вопроса {}: {}", questionId, lastActivity);
                return Optional.ofNullable(lastActivity);
            }
        } catch (StackOverflowQuestionNotFoundException | StackOverflowClientException e) {
            throw e;
        } catch (Exception e) {
            log.error("Ошибка при получении обновления вопроса {}", questionId, e);
            throw new UpdateFetchingQuestionException(e);
        }
        return Optional.empty();
    }

    public Optional<StackOverflowEventDetails> fetchLastActivity(Long questionId) {
        try {
            var answersResponse = restClient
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

            var commentsResponse = restClient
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
                    comment.body() != null && comment.body().length() > 200
                        ? comment.body().substring(0, 200) + "..."
                        : comment.body(),
                    comment.owner().displayName(),
                    comment.creationDate()));

            return Stream.of(latestAnswer, latestComment)
                .filter(Optional::isPresent)
                .map(Optional::get)
                .max(Comparator.comparing(StackOverflowEventDetails::creationDate));
        } catch (Exception e) {
            log.error("Ошибка при получении последней активности для вопроса {}", questionId, e);
            return Optional.empty();
        }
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
                .onStatus(status -> status == HttpStatus.NOT_FOUND, (req, res) -> {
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
            log.error("Ошибка при проверке существования вопроса {}", questionId, e);
            return false;
        }
    }
}
