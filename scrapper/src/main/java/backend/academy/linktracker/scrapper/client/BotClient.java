package backend.academy.linktracker.scrapper.client;

import backend.academy.linktracker.scrapper.dto.LinkUpdate;
import backend.academy.linktracker.scrapper.exceptions.bot.BotClientException;
import backend.academy.linktracker.scrapper.exceptions.bot.BotServerException;
import backend.academy.linktracker.scrapper.exceptions.bot.UpdateSendingToBotException;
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
        try {
            restClient
                    .post()
                    .uri("/updates")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(linkUpdate)
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, (req, resp) -> {
                        String body = new String(resp.getBody().readAllBytes());
                        log.atError()
                                .setMessage("Ошибка клиента в отправке Bot обновления")
                                .addKeyValue("status", resp.getStatusCode())
                                .addKeyValue("body", body)
                                .log();
                        throw new BotClientException(
                                resp.getStatusCode(),
                                resp.getHeaders(),
                                resp.getBody().readAllBytes(),
                                resp.getHeaders().getAcceptCharset().getFirst());
                    })
                    .onStatus(HttpStatusCode::is5xxServerError, (req, resp) -> {
                        log.atError()
                                .setMessage("Ошибка сервера в отправке Bot обновления")
                                .addKeyValue("status", resp.getStatusCode())
                                .log();
                        throw new BotServerException(
                                resp.getStatusCode(),
                                resp.getHeaders(),
                                resp.getBody().readAllBytes(),
                                resp.getHeaders().getAcceptCharset().getFirst());
                    })
                    .toBodilessEntity();

            log.atInfo()
                    .setMessage("Обновление отправлено в Bot для ссылки")
                    .addKeyValue("url", linkUpdate.url())
                    .log();
        } catch (BotClientException | BotServerException e) {
            throw e;
        } catch (Exception e) {
            log.atError()
                    .setMessage("Неожиданная ошибка при отправке обновления в Bot")
                    .addKeyValue("url", linkUpdate.url())
                    .setCause(e)
                    .log();
            throw new UpdateSendingToBotException(e);
        }
    }
}
