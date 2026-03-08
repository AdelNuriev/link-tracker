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
                        log.warn("StackOverflow question not found: {}", questionId);
                    })
                    .onStatus(status -> status.is4xxClientError() && status != HttpStatus.NOT_FOUND, (req, resp) -> {
                        log.error(
                                "StackOverflow API client error for question {}: {}", questionId, resp.getStatusCode());
                    })
                    .onStatus(HttpStatusCode::is5xxServerError, (req, resp) -> {
                        log.error(
                                "StackOverflow API server error for question {}: {}", questionId, resp.getStatusCode());
                    })
                    .body(StackOverflowQuestionResponse.class);

            if (response != null
                    && response.items() != null
                    && !response.items().isEmpty()) {
                OffsetDateTime lastActivity = response.items().getFirst().lastActivityDate();
                log.debug("Fetched last activity for question {}: {}", questionId, lastActivity);
                return Optional.ofNullable(lastActivity);
            }
        } catch (Exception e) {
            log.error("Error fetching from StackOverflow for question {}", questionId, e);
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
                        throw new RuntimeException("NOT_FOUND");
                    })
                    .toBodilessEntity();

            return true;
        } catch (RuntimeException e) {
            if (e.getMessage().equals("NOT_FOUND")) {
                return false;
            }
            log.error("Error checking StackOverflow question {}", questionId, e);
            return false;
        }
    }
}
