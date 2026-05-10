package backend.academy.linktracker.bot.client;

import backend.academy.linktracker.bot.dto.ReturningLinkResponse;
import backend.academy.linktracker.bot.dto.TrackLinkRequest;
import backend.academy.linktracker.bot.dto.UntrackLinkRequest;
import backend.academy.linktracker.bot.exceptions.LinkAlreadyExistsException;
import backend.academy.linktracker.bot.exceptions.LinkNotFoundException;
import backend.academy.linktracker.bot.exceptions.ScrapperClientException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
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
            throw new ScrapperClientException("Не удалось зарегистрировать чат: " + chatId, e);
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
                    .onStatus(HttpStatusCode::isError, (req, res) -> {
                        throw new ScrapperClientException("Ошибка получения ссылок: " + res.getStatusCode(), null);
                    })
                    .body(new ParameterizedTypeReference<List<ReturningLinkResponse>>() {});

            return response != null ? response : List.of();
        } catch (ScrapperClientException e) {
            throw e;
        } catch (Exception e) {
            throw new ScrapperClientException("Неожиданная ошибка при вызове /links", e);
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
                    .onStatus(status -> status == HttpStatus.CONFLICT, (req, res) -> {
                        throw new LinkAlreadyExistsException(request.link());
                    })
                    .onStatus(HttpStatusCode::isError, (req, res) -> {
                        throw new ScrapperClientException("Ошибка отслеживания ссылки: " + res.getStatusCode(), null);
                    })
                    .body(ReturningLinkResponse.class);
        } catch (LinkAlreadyExistsException e) {
            throw e;
        } catch (Exception e) {
            throw new ScrapperClientException("Не удалось начать отслеживание ссылки: " + request.link(), e);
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
                    .onStatus(status -> status == HttpStatus.NOT_FOUND, (req, res) -> {
                        throw new LinkNotFoundException(request.link());
                    })
                    .onStatus(HttpStatusCode::isError, (req, res) -> {
                        throw new ScrapperClientException(
                                "Ошибка прекращения отслеживания ссылки: " + res.getStatusCode(), null);
                    })
                    .body(ReturningLinkResponse.class);
        } catch (LinkNotFoundException e) {
            throw e;
        } catch (Exception e) {
            throw new ScrapperClientException("Не удалось прекратить отслеживание ссылки: " + request.link(), e);
        }
    }
}
