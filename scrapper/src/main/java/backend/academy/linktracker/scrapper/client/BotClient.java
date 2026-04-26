package backend.academy.linktracker.scrapper.client;

import backend.academy.linktracker.scrapper.dto.LinkUpdate;
import backend.academy.linktracker.scrapper.exceptions.bot.BotClientException;
import backend.academy.linktracker.scrapper.exceptions.bot.BotServerException;
import backend.academy.linktracker.scrapper.exceptions.bot.UpdateSendingToBotException;
import backend.academy.linktracker.scrapper.service.UpdateSender;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Slf4j
@Component
@RequiredArgsConstructor
public class BotClient implements UpdateSender {

    private final RestClient restClient;

    @Override
    public void sendUpdate(LinkUpdate linkUpdate) {
        try {
            restClient
                .post()
                .uri("/updates")
                .contentType(MediaType.APPLICATION_JSON)
                .body(linkUpdate)
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, (req, res) -> {
                    String body = new String(res.getBody().readAllBytes());
                    log.error("Ошибка клиента при отправке обновления в бот: статус {}, тело: {}",
                        res.getStatusCode(), body);
                    throw new BotClientException(
                        res.getStatusCode(),
                        res.getHeaders(),
                        res.getBody().readAllBytes(),
                        res.getHeaders().getAcceptCharset().getFirst());
                })
                .onStatus(HttpStatusCode::is5xxServerError, (req, res) -> {
                    log.error("Ошибка сервера при отправке обновления в бот: статус {}",
                        res.getStatusCode());
                    throw new BotServerException(
                        res.getStatusCode(),
                        res.getHeaders(),
                        res.getBody().readAllBytes(),
                        res.getHeaders().getAcceptCharset().getFirst());
                })
                .toBodilessEntity();

            log.info("Обновление отправлено в бот для ссылки {}", linkUpdate.url());
        } catch (BotClientException | BotServerException e) {
            throw e;
        } catch (Exception e) {
            log.error("Неожиданная ошибка при отправке обновления в бот для ссылки {}",
                linkUpdate.url(), e);
            throw new UpdateSendingToBotException(e);
        }
    }
}
