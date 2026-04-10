package backend.academy.linktracker.bot.client;

import backend.academy.linktracker.bot.dto.ReturningLinkResponse;
import backend.academy.linktracker.bot.dto.TrackLinkRequest;
import backend.academy.linktracker.bot.dto.UntrackLinkRequest;
import backend.academy.linktracker.bot.exceptions.LinkAlreadyExistsException;
import backend.academy.linktracker.bot.exceptions.LinkNotFoundException;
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

    public void registerChat(Long chatId) {
        try {
            restClient.post().uri("/tg-chat/{id}", chatId).retrieve().toBodilessEntity();
        } catch (Exception e) {
            log.atWarn()
                    .setMessage("Ошибка регистрации чата")
                    .addKeyValue("chatId", chatId)
                    .setCause(e)
                    .log();
        }
    }

    public List<ReturningLinkResponse> listLinks(Long chatId) {
        try {
            List<ReturningLinkResponse> response = restClient
                    .get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/links")
                            .queryParam("chatId", chatId)
                            .build())
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<ReturningLinkResponse>>() {});

            return response != null ? response : List.of();
        } catch (Exception e) {
            log.atError()
                    .setMessage("Ошибка в получении ссылки для чата от Scrapper")
                    .addKeyValue("chatId", chatId)
                    .setCause(e)
                    .log();
            return List.of();
        }
    }

    public ReturningLinkResponse trackLink(TrackLinkRequest request) {
        try {
            return restClient
                    .post()
                    .uri("/links")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .onStatus(status -> status == HttpStatus.CONFLICT, (req, resp) -> {
                        throw new LinkAlreadyExistsException(request.link());
                    })
                    .body(ReturningLinkResponse.class);
        } catch (Exception e) {
            log.atError()
                    .setMessage("Сбой в комманде отслеживании ссылки от Scrapper")
                    .addKeyValue("link", request.link())
                    .setCause(e)
                    .log();
            throw e;
        }
    }

    public ReturningLinkResponse untrackLink(UntrackLinkRequest request) {
        try {
            return restClient
                    .method(HttpMethod.DELETE)
                    .uri("/links")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .onStatus(status -> status == HttpStatus.NOT_FOUND, (req, resp) -> {
                        throw new LinkNotFoundException(request.link());
                    })
                    .body(ReturningLinkResponse.class);
        } catch (Exception e) {
            log.atError()
                    .setMessage("Сбой в комманде прекращении отслеживания ссылки от Scrapper")
                    .addKeyValue("link", request.link())
                    .setCause(e)
                    .log();
            throw e;
        }
    }
}
