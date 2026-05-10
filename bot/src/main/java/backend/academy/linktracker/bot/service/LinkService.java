package backend.academy.linktracker.bot.service;

import backend.academy.linktracker.bot.client.ScrapperClient;
import backend.academy.linktracker.bot.dto.ReturningLinkResponse;
import backend.academy.linktracker.bot.dto.TrackLinkRequest;
import backend.academy.linktracker.bot.dto.UntrackLinkRequest;
import backend.academy.linktracker.bot.exceptions.BotServiceException;
import backend.academy.linktracker.bot.exceptions.LinkAlreadyExistsException;
import backend.academy.linktracker.bot.exceptions.LinkNotFoundException;
import java.util.List;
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
        try {
            scrapperClient.trackLink(new TrackLinkRequest(chatId, url, tags));
        } catch (LinkAlreadyExistsException e) {
            throw e;
        } catch (Exception e) {
            log.error("Не удалось начать отслеживание ссылки {} для чата {}", url, chatId, e);
            throw new BotServiceException("Ошибка при отслеживании ссылки", e);
        }
    }

    public void untrackLink(Long chatId, String url) {
        try {
            scrapperClient.untrackLink(new UntrackLinkRequest(chatId, url));
        } catch (LinkNotFoundException e) {
            throw e;
        } catch (Exception e) {
            log.error("Не удалось прекратить отслеживание ссылки {} для чата {}", url, chatId, e);
            throw new BotServiceException("Ошибка при прекращении отслеживания ссылки", e);
        }
    }

    public List<ReturningLinkResponse> getAllLinks(Long chatId) {
        try {
            return scrapperClient.listLinks(chatId);
        } catch (Exception e) {
            log.error("Не удалось получить ссылки для чата {}", chatId, e);
            throw new BotServiceException("Ошибка при получении ссылок", e);
        }
    }

    public List<ReturningLinkResponse> getLinksByTag(Long chatId, String tag) {
        try {
            return getAllLinks(chatId).stream()
                    .filter(link -> link.tags() != null && link.tags().contains(tag))
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("Не удалось получить ссылки по тегу {} для чата {}", tag, chatId, e);
            return List.of();
        }
    }
}
