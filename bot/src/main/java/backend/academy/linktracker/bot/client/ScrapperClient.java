package backend.academy.linktracker.bot.client;

import backend.academy.linktracker.bot.dto.ReturningLinkResponse;
import backend.academy.linktracker.bot.dto.TrackLinkRequest;
import backend.academy.linktracker.bot.dto.UntrackLinkRequest;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Slf4j
@Component
@RequiredArgsConstructor
public class ScrapperClient {

    private final RestClient restClient;

    public List<ReturningLinkResponse> listLinks() {
        log.info("Getting all links from Scrapper");

        try {
            List<ReturningLinkResponse> response = restClient
                    .get()
                    .uri("/links")
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<ReturningLinkResponse>>() {});

            return response != null ? response : List.of();
        } catch (Exception e) {
            log.error("Error getting links from Scrapper", e);
            return List.of();
        }
    }

    public ReturningLinkResponse trackLink(TrackLinkRequest request) {
        log.info("Tracking link in Scrapper: {}", request.link());

        return restClient
                .post()
                .uri("/links")
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .onStatus(status -> status == HttpStatus.CONFLICT, (req, resp) -> {
                    throw new RuntimeException("Link already exists: " + request.link());
                })
                .body(ReturningLinkResponse.class);
    }

    public ReturningLinkResponse untrackLink(UntrackLinkRequest request) {
        log.info("Untracking link in Scrapper: {}", request.link());

        return restClient
                .method(HttpMethod.DELETE)
                .uri("/links")
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .onStatus(status -> status == HttpStatus.NOT_FOUND, (req, resp) -> {
                    throw new RuntimeException("Link not found: " + request.link());
                })
                .body(ReturningLinkResponse.class);
    }
}
