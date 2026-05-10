package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.client.BotClient;
import backend.academy.linktracker.scrapper.dto.LinkUpdate;
import backend.academy.linktracker.scrapper.dto.api.GitHubEventDetails;
import backend.academy.linktracker.scrapper.dto.api.StackOverflowEventDetails;
import backend.academy.linktracker.scrapper.model.Chat;
import backend.academy.linktracker.scrapper.model.FailedLinkReport;
import backend.academy.linktracker.scrapper.model.Link;
import backend.academy.linktracker.scrapper.properties.SchedulerProperties;
import backend.academy.linktracker.scrapper.repository.orm.ChatRepository;
import backend.academy.linktracker.scrapper.repository.orm.LinkRepository;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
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
    private final SchedulerProperties properties;
    private final ExecutorService executor = Executors.newFixedThreadPool(properties.getThreads());

    @Scheduled(fixedDelayString = "${app.scheduler.interval}")
    public void checkForUpdates() {
        if (!properties.isEnabled()) {
            log.atDebug().setMessage("Планировщик отключен").log();
            return;
        }

        log.atInfo().setMessage("Начало проверки обновлений ссылок").log();

        OffsetDateTime threshold = OffsetDateTime.now().minusNanos(properties.getStaleThreshold() * 1_000_000);
        List<Link> staleLinks = linkRepository.findLinksToCheck(threshold);

        if (staleLinks.isEmpty()) {
            log.atDebug().setMessage("Нет ссылок для проверки").log();
            return;
        }

        log.atInfo()
                .setMessage("Найдены ссылки для проверки")
                .addKeyValue("count", staleLinks.size())
                .log();

        List<List<Link>> batches = partition(staleLinks, properties.getBatchSize());
        List<FailedLinkReport> failures = new CopyOnWriteArrayList<>();

        for (List<Link> batch : batches) {
            List<CompletableFuture<Void>> futures = batch.stream()
                    .map(link -> CompletableFuture.runAsync(() -> processLink(link, failures), executor))
                    .toList();

            CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
        }

        if (!failures.isEmpty()) {
            log.atWarn()
                    .setMessage("Обработка некоторых ссылок завершилась с ошибкой")
                    .addKeyValue("failedCount", failures.size())
                    .addKeyValue("failures", failures)
                    .log();
        }

        log.atInfo()
                .setMessage("Проверка обновлений завершена")
                .addKeyValue("processedCount", staleLinks.size())
                .addKeyValue("failedCount", failures.size())
                .log();
    }

    private void processLink(Link link, List<FailedLinkReport> failures) {
        try {
            log.atDebug()
                    .setMessage("Обработка ссылки")
                    .addKeyValue("linkId", link.getId())
                    .addKeyValue("url", link.getUrl())
                    .log();

            LinkCheckerService.CheckResult checkResult = linkChecker.checkForUpdates(link.getUrl());

            if (checkResult == null) {
                log.atDebug()
                        .setMessage("Результат проверки отсутствует")
                        .addKeyValue("linkId", link.getId())
                        .addKeyValue("url", link.getUrl())
                        .log();
                return;
            }

            link.setCheckedAt(OffsetDateTime.now());

            if (link.getUpdatedAt() == null || checkResult.lastUpdateTime().isAfter(link.getUpdatedAt())) {
                log.atInfo()
                        .setMessage("Обнаружено обновление ссылки")
                        .addKeyValue("linkId", link.getId())
                        .addKeyValue("url", link.getUrl())
                        .addKeyValue("oldUpdateTime", link.getUpdatedAt())
                        .addKeyValue("newUpdateTime", checkResult.lastUpdateTime())
                        .log();

                link.setUpdatedAt(checkResult.lastUpdateTime());
                linkRepository.save(link);
                notifySubscribers(link, checkResult.eventDetails());
            } else {
                linkRepository.save(link);
                log.atDebug()
                        .setMessage("Обновлений не обнаружено")
                        .addKeyValue("linkId", link.getId())
                        .addKeyValue("url", link.getUrl())
                        .log();
            }
        } catch (Exception e) {
            failures.add(new FailedLinkReport(link.getId(), link.getUrl(), e.getMessage()));
            log.atError()
                    .setMessage("Ошибка при обработке ссылки")
                    .addKeyValue("linkId", link.getId())
                    .addKeyValue("url", link.getUrl())
                    .setCause(e)
                    .log();
        }
    }

    private void notifySubscribers(Link link, Object details) {
        List<Chat> chats = chatRepository.getSubscribedChats(link);

        log.atDebug()
                .setMessage("Уведомление подписчиков об обновлении")
                .addKeyValue("linkId", link.getId())
                .addKeyValue("url", link.getUrl())
                .addKeyValue("subscribersCount", chats.size())
                .log();

        for (Chat chat : chats) {
            String description = buildDescription(details, link.getUrl());

            LinkUpdate update = LinkUpdate.builder()
                    .id(link.getId())
                    .url(link.getUrl())
                    .chatId(chat.getId())
                    .description(description)
                    .details(details)
                    .build();

            try {
                botClient.sendUpdate(update);
                log.atInfo()
                        .setMessage("Уведомление отправлено подписчику")
                        .addKeyValue("linkId", link.getId())
                        .addKeyValue("chatId", chat.getId())
                        .log();
            } catch (Exception e) {
                log.atError()
                        .setMessage("Ошибка при отправке уведомления подписчику")
                        .addKeyValue("linkId", link.getId())
                        .addKeyValue("chatId", chat.getId())
                        .setCause(e)
                        .log();
            }
        }
    }

    private String buildDescription(Object details, String url) {
        if (details instanceof GitHubEventDetails gh) {
            return String.format(
                    """
                    Обновление в GitHub репозитории
                    Ссылка: %s
                    Тип события: %s
                    Название: %s
                    Пользователь: %s
                    Время создания: %s
                    Превью: %s""",
                    url,
                    gh.eventType(),
                    gh.title(),
                    gh.userLogin(),
                    gh.createdAt(),
                    gh.previewBody() != null ? gh.previewBody() : "Нет описания");
        } else if (details instanceof StackOverflowEventDetails so) {
            return String.format(
                    """
                    Обновление в StackOverflow вопросе
                    Ссылка: %s
                    Тема вопроса: %s
                    Пользователь: %s
                    Время создания: %s
                    Превью: %s""",
                    url,
                    so.questionTitle(),
                    so.userDisplayName(),
                    so.creationDate(),
                    so.previewBody() != null ? so.previewBody() : "Нет содержимого");
        } else {
            return String.format("Обнаружены обновления по ссылке %s", url);
        }
    }

    private <T> List<List<T>> partition(List<T> list, int size) {
        List<List<T>> partitions = new ArrayList<>();
        for (int i = 0; i < list.size(); i += size) {
            partitions.add(new ArrayList<>(list.subList(i, Math.min(i + size, list.size()))));
        }
        return partitions;
    }
}
