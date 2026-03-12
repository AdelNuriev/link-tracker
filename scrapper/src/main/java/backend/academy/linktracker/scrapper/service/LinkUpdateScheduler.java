package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.client.BotClient;
import backend.academy.linktracker.scrapper.dto.LinkUpdate;
import backend.academy.linktracker.scrapper.model.Chat;
import backend.academy.linktracker.scrapper.model.Link;
import backend.academy.linktracker.scrapper.repository.ChatRepository;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class LinkUpdateScheduler {

    private final LinkRepository linkRepository;
    private final ChatRepository chatRepository;
    private final LinkCheckerService linkChecker;
    private final BotClient botClient;

    @Scheduled(fixedDelayString = "${app.scheduler.interval}")
    public void checkForUpdates() {
        log.info("Starting scheduled link check");

        List<Link> allLinks = linkRepository.getLinks();

        if (allLinks.isEmpty()) {
            log.debug("No links to check");
            return;
        }

        log.info("Checking {} links for updates", allLinks.size());
        int updatedCount = 0;

        for (Link link : allLinks) {
            try {
                OffsetDateTime lastUpdate = linkChecker.checkForUpdates(link.getUrl());

                if (lastUpdate == null) {
                    log.debug("Could not fetch update time for link: {}", link.getUrl());
                    continue;
                }

                link.setCheckedAt(OffsetDateTime.now());

                if (link.getUpdatedAt() == null || lastUpdate.isAfter(link.getUpdatedAt())) {
                    log.info("Update detected for link: {}. Old: {}, New: {}",
                        link.getUrl(), link.getUpdatedAt(), lastUpdate);

                    OffsetDateTime oldUpdateTime = link.getUpdatedAt();
                    link.setUpdatedAt(lastUpdate);
                    linkRepository.update(link);

                    List<Chat> subscribedChats = chatRepository.getChats().stream()
                        .filter(chat -> chat.getLinks().stream()
                            .anyMatch(l -> l.getUrl().equals(link.getUrl())))
                        .toList();

                    for (Chat chat : subscribedChats) {
                        String description = String.format(
                            "Обнаружены обновления по ссылке %s\n%s → %s",
                            link.getUrl(),
                            oldUpdateTime != null ? oldUpdateTime.toString() : "никогда",
                            lastUpdate
                        );

                        LinkUpdate update = LinkUpdate.builder()
                            .id(link.getId())
                            .url(link.getUrl())
                            .description(description)
                            .chatId(chat.getId())
                            .build();

                        try {
                            botClient.sendUpdate(update);
                            log.info("Update notification sent to chat {} for link {}",
                                chat.getId(), link.getUrl());
                        } catch (Exception e) {
                            log.error("Failed to send update to chat {} for link {}",
                                chat.getId(), link.getUrl(), e);
                        }
                    }

                    updatedCount++;
                } else {
                    log.debug("No updates for link: {}", link.getUrl());
                    linkRepository.update(link);
                }

            } catch (Exception e) {
                log.error("Error checking link: {}", link.getUrl(), e);
            }
        }

        log.info("Finished scheduled link check. Detected {} updated links", updatedCount);
    }
}
