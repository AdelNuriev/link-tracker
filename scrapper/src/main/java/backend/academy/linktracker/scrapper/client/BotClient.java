package backend.academy.linktracker.scrapper.client;

import backend.academy.linktracker.scrapper.dto.LinkUpdate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

@Slf4j
@RequiredArgsConstructor
public class BotClient {

    private final RestClient restClient;

    public void sendUpdate(LinkUpdate linkUpdate) {
        restClient
                .post()
                .uri("/updates")
                .contentType(MediaType.APPLICATION_JSON)
                .body(linkUpdate)
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, (req, resp) -> {
                    log.error(
                            "Client error sending update to Bot. Status: {}, Body: {}",
                            resp.getStatusCode(),
                            new String(resp.getBody().readAllBytes()));
                })
                .onStatus(HttpStatusCode::is5xxServerError, (req, resp) -> {
                    log.error("Server error sending update to Bot. Status: {}", resp.getStatusCode());
                })
                .toBodilessEntity();

        log.info("Update sent to Bot for link: {}", linkUpdate.url());
    }
}
