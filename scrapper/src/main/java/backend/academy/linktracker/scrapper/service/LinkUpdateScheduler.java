package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.client.BotClient;
import backend.academy.linktracker.scrapper.dto.LinkUpdate;
import backend.academy.linktracker.scrapper.model.Chat;
import backend.academy.linktracker.scrapper.model.Link;
import backend.academy.linktracker.scrapper.repository.orm.ChatRepository;
import backend.academy.linktracker.scrapper.repository.orm.LinkRepository;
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
        log.info("Начало постепенной проверки за ссылками");

        List<Link> allLinks = linkRepository.findAll();

        if (allLinks.isEmpty()) {
            log.debug("Нет ссылок для проверок");
            return;
        }

        log.atInfo()
            .setMessage("На проверке есть ссылки")
            .addKeyValue("count", allLinks.size())
            .log();
        int updatedCount = 0;

        for (Link link : allLinks) {
            try {
                OffsetDateTime lastUpdate = linkChecker.checkForUpdates(link.getUrl());

                if (lastUpdate == null) {
                    log.atDebug()
                        .setMessage("Не удалось найти последнее время обновления для ссылки")
                        .addKeyValue("url", link.getUrl())
                        .log();
                    continue;
                }

                link.setCheckedAt(OffsetDateTime.now());

                if (link.getUpdatedAt() == null || lastUpdate.isAfter(link.getUpdatedAt())) {
                    log.atInfo()
                        .setMessage("Обновление обнаружено для ссылки")
                        .addKeyValue("url", link.getUrl())
                        .addKeyValue("updatedAt", link.getUpdatedAt())
                        .addKeyValue("lastUpdate", lastUpdate)
                        .log();

                    OffsetDateTime oldUpdateTime = link.getUpdatedAt();
                    link.setUpdatedAt(lastUpdate);
                    linkRepository.save(link);

                    List<Chat> subscribedChats = chatRepository.findAll().stream()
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
                            log.atInfo()
                                .setMessage("Уведомление об обновлении отправлено")
                                .addKeyValue("url", link.getUrl())
                                .addKeyValue("chatId", chat.getId())
                                .log();
                        } catch (Exception e) {
                            log.atInfo()
                                .setMessage("Сбой в отправке уведомления об обновлении")
                                .addKeyValue("url", link.getUrl())
                                .addKeyValue("chatId", chat.getId())
                                .setCause(e)
                                .log();
                        }
                    }

                    updatedCount++;
                } else {
                    log.atDebug()
                        .setMessage("Нет обновлений для ссылки")
                        .addKeyValue("url", link.getUrl())
                        .log();
                    linkRepository.save(link);
                }

            } catch (Exception e) {
                log.atError()
                    .setMessage("Ошибка в проверки обновления ссылки")
                    .addKeyValue("url", link.getUrl())
                    .setCause(e)
                    .log();
            }
        }

        log.atInfo()
            .setMessage("Поиск обновлений закончен. Всего обновлений")
            .addKeyValue("count", updatedCount)
            .log();
    }
}
