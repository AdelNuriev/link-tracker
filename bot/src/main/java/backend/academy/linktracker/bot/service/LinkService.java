package backend.academy.linktracker.bot.service;

import backend.academy.linktracker.bot.client.ScrapperClient;
import backend.academy.linktracker.bot.dto.ReturningLinkResponse;
import backend.academy.linktracker.bot.dto.TrackLinkRequest;
import backend.academy.linktracker.bot.dto.UntrackLinkRequest;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class LinkService {

    private final ScrapperClient scrapperClient;
    private final Map<String, List<Long>> subscribers = new ConcurrentHashMap<>();

    public boolean isLinkTrackedByUser(Long chatId, String url) {
        List<Long> subs = subscribers.get(url);
        return subs != null && subs.contains(chatId);
    }

    public boolean isLinkExists(String url) {
        return scrapperClient.listLinks().stream().anyMatch(link -> link.url().equals(url));
    }

    public void trackLink(Long chatId, String url, List<String> tags) {
        log.info("Tracking link for chat {}: {} with tags {}", chatId, url, tags);

        if (!isLinkExists(url)) {
            scrapperClient.trackLink(new TrackLinkRequest(url, tags));
        }

        subscribers.computeIfAbsent(url, k -> new CopyOnWriteArrayList<>()).add(chatId);
    }

    public void untrackLink(Long chatId, String url) {
        log.info("Untracking link for chat {}: {}", chatId, url);

        List<Long> subs = subscribers.get(url);
        if (subs != null) {
            subs.remove(chatId);

            if (subs.isEmpty()) {
                scrapperClient.untrackLink(new UntrackLinkRequest(url));
                subscribers.remove(url);
            }
        }
    }

    public List<ReturningLinkResponse> getLinksByTag(String tag) {
        return getAllLinks().stream()
                .filter(link -> link.tags() != null && link.tags().contains(tag))
                .collect(Collectors.toList());
    }

    public List<Long> getSubscribersForLink(String url) {
        return subscribers.getOrDefault(url, List.of());
    }

    public List<ReturningLinkResponse> getAllLinks() {
        return scrapperClient.listLinks();
    }
}
