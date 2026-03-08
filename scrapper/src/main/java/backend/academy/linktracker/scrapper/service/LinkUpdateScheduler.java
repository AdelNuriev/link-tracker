package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.client.BotClient;
import backend.academy.linktracker.scrapper.dto.LinkUpdate;
import backend.academy.linktracker.scrapper.model.Link;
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
    private final LinkCheckerService linkChecker;
    private final BotClient botClient;

    @Scheduled(fixedDelayString = "${app.scheduler.interval}")
    public void checkForUpdates() {
        log.info("Starting scheduled link check");

        List<Link> links = linkRepository.getLinks();

        if (links.isEmpty()) {
            log.debug("No links to check");
            return;
        }

        log.info("Checking {} links for updates", links.size());
        int updatedCount = 0;

        for (Link link : links) {
            try {
                log.debug("Checking link: {}", link.getUrl());

                OffsetDateTime lastUpdate = linkChecker.checkForUpdates(link.getUrl());

                if (lastUpdate != null) {
                    Link updatedLink = new Link();
                    updatedLink.setId(link.getId());
                    updatedLink.setUrl(link.getUrl());
                    updatedLink.setTags(link.getTags());
                    updatedLink.setUpdatedAt(lastUpdate);
                    updatedLink.setCheckedAt(OffsetDateTime.now());

                    if (link.getUpdatedAt() == null || lastUpdate.isAfter(link.getUpdatedAt())) {
                        log.info(
                                "Update detected for link: {}. Old: {}, New: {}",
                                link.getUrl(),
                                link.getUpdatedAt(),
                                lastUpdate);

                        linkRepository.update(updatedLink);

                        LinkUpdate update = LinkUpdate.builder()
                                .id(link.getId())
                                .url(link.getUrl())
                                .description("Обнаружены обновления по ссылке")
                                .build();

                        botClient.sendUpdate(update);
                        updatedCount++;
                    } else {
                        log.debug("No updates for link: {}", link.getUrl());

                        updatedLink.setUpdatedAt(link.getUpdatedAt());
                        linkRepository.update(updatedLink);
                    }
                }
            } catch (Exception e) {
                log.error("Error checking link: {}", link.getUrl(), e);
            }
        }

        log.info("Finished scheduled link check. Updated {} links", updatedCount);
    }
}
