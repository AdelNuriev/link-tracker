package backend.academy.linktracker.scrapper.client;

import backend.academy.linktracker.scrapper.dto.LinkUpdate;
import backend.academy.linktracker.scrapper.exceptions.bot.BotClientException;
import backend.academy.linktracker.scrapper.exceptions.bot.BotServerException;
import backend.academy.linktracker.scrapper.exceptions.bot.UpdateSendingToBotException;
import backend.academy.linktracker.scrapper.service.UpdateSender;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Slf4j
@Component
@RequiredArgsConstructor
public class BotClient implements UpdateSender {

    @Qualifier("botRestClient")
    private final RestClient restClient;

    @Override
    public void sendUpdate(LinkUpdate linkUpdate) {
        try {
            log.atDebug()
                    .setMessage("Отправка обновления в бот")
                    .addKeyValue("url", linkUpdate.url())
                    .addKeyValue("chatId", linkUpdate.chatId())
                    .log();

            restClient
                    .post()
                    .uri("/updates")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(linkUpdate)
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, (req, res) -> {
                        String body = new String(res.getBody().readAllBytes());
                        log.atError()
                                .setMessage("Ошибка клиента при отправке обновления в бот")
                                .addKeyValue("status", res.getStatusCode())
                                .addKeyValue("body", body)
                                .log();
                        throw new BotClientException(
                                res.getStatusCode(),
                                res.getHeaders(),
                                res.getBody().readAllBytes(),
                                res.getHeaders().getAcceptCharset().getFirst());
                    })
                    .onStatus(HttpStatusCode::is5xxServerError, (req, res) -> {
                        log.atError()
                                .setMessage("Ошибка сервера при отправке обновления в бот")
                                .addKeyValue("status", res.getStatusCode())
                                .log();
                        throw new BotServerException(
                                res.getStatusCode(),
                                res.getHeaders(),
                                res.getBody().readAllBytes(),
                                res.getHeaders().getAcceptCharset().getFirst());
                    })
                    .toBodilessEntity();

            log.atInfo()
                    .setMessage("Обновление успешно отправлено в бот")
                    .addKeyValue("url", linkUpdate.url())
                    .addKeyValue("chatId", linkUpdate.chatId())
                    .log();
        } catch (BotClientException | BotServerException e) {
            throw e;
        } catch (Exception e) {
            log.atError()
                    .setMessage("Неожиданная ошибка при отправке обновления в бот")
                    .addKeyValue("url", linkUpdate.url())
                    .setCause(e)
                    .log();
            throw new UpdateSendingToBotException(e);
        }
    }
}
