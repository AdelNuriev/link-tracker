package backend.academy.linktracker.bot.service;

import backend.academy.linktracker.bot.client.ScrapperClient;
import backend.academy.linktracker.bot.dto.ReturningLinkResponse;
import backend.academy.linktracker.bot.dto.TrackLinkRequest;
import backend.academy.linktracker.bot.dto.UntrackLinkRequest;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class LinkService {

    private final ScrapperClient scrapperClient;

    public void trackLink(Long chatId, String url, List<String> tags) {
        executeWithLogging(
                () -> scrapperClient.trackLink(new TrackLinkRequest(chatId, url, tags)),
                "Сбой в отслеживание ссылки в чате",
                url,
                chatId,
                null);
    }

    public void untrackLink(Long chatId, String url) {
        executeWithLogging(
                () -> scrapperClient.untrackLink(new UntrackLinkRequest(chatId, url)),
                "Сбой в прекращении отслеживания ссылки для чата",
                url,
                chatId,
                null);
    }

    public List<ReturningLinkResponse> getAllLinks(Long chatId) {
        return executeWithLogging(
                () -> scrapperClient.listLinks(chatId),
                "Сбой в получении всех ссылок для чата",
                null,
                chatId,
                List.of());
    }

    public List<ReturningLinkResponse> getLinksByTag(Long chatId, String tag) {
        try {
            return getAllLinks(chatId).stream()
                    .filter(link -> link.tags() != null && link.tags().contains(tag))
                    .collect(Collectors.toList());
        } catch (RuntimeException e) {
            log.atError()
                    .setMessage("Сбой в получении всех ссылок по тегу для чата")
                    .addKeyValue("tag", tag)
                    .addKeyValue("chatId", chatId)
                    .setCause(e)
                    .log();
            return List.of();
        }
    }

    private <T> T executeWithLogging(Supplier<T> action, String message, String url, Long chatId, T defaultValue) {
        try {
            return action.get();
        } catch (RuntimeException e) {
            logError(message, url, chatId, e);
            return defaultValue;
        }
    }

    private void logError(String message, String url, Long chatId, Exception e) {
        var logBuilder =
                log.atError().setMessage(message).addKeyValue("chatId", chatId).setCause(e);

        if (url != null) {
            logBuilder = logBuilder.addKeyValue("url", url);
        }

        logBuilder.log();
    }
}
