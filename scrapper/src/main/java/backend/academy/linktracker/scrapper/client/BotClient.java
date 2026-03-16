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
                    log.atError()
                        .setMessage("Ошибка клиента в отправке Bot обновления со статусом и телом запроса")
                        .addKeyValue("status", resp.getStatusCode())
                        .addKeyValue("body", new String(resp.getBody().readAllBytes()))
                        .log();
                })
                .onStatus(HttpStatusCode::is5xxServerError, (req, resp) -> {
                    log.atError()
                        .setMessage("Ошибка сервера в отправке Bot обновения со статусом")
                        .addKeyValue("status", resp.getStatusCode())
                        .log();
                })
                .toBodilessEntity();

        log.atInfo()
            .setMessage("Обновление отправлено в Bot для ссылки")
            .addKeyValue("url", linkUpdate.url())
            .log();
    }
}
