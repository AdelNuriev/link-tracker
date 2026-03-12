package backend.academy.linktracker.bot.service;

import backend.academy.linktracker.bot.client.ScrapperClient;
import backend.academy.linktracker.bot.dto.ReturningLinkResponse;
import backend.academy.linktracker.bot.dto.TrackLinkRequest;
import backend.academy.linktracker.bot.dto.UntrackLinkRequest;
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
        } catch (Exception e) {
            log.error("Failed to track link: {} for chat {}", url, chatId, e);
            throw e;
        }
    }

    public void untrackLink(Long chatId, String url) {
        try {
            scrapperClient.untrackLink(new UntrackLinkRequest(chatId, url));
        } catch (Exception e) {
            log.error("Failed to untrack link: {} for chat {}", url, chatId, e);
            throw e;
        }
    }

    public List<ReturningLinkResponse> getAllLinks(Long chatId) {
        try {
            return scrapperClient.listLinks(chatId);
        } catch (Exception e) {
            log.error("Failed to get all links for chat {}", chatId, e);
            return List.of();
        }
    }

    public List<ReturningLinkResponse> getLinksByTag(Long chatId, String tag) {
        try {
            return getAllLinks(chatId).stream()
                .filter(link -> link.tags() != null && link.tags().contains(tag))
                .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("Failed to get links by tag: {} for chat {}", tag, chatId, e);
            return List.of();
        }
    }
}
