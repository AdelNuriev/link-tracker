package backend.academy.linktracker.scrapper.controller;

import backend.academy.linktracker.scrapper.dto.service.ReturningLinkResponse;
import backend.academy.linktracker.scrapper.dto.service.TrackLinkRequest;
import backend.academy.linktracker.scrapper.dto.service.UntrackLinkRequest;
import backend.academy.linktracker.scrapper.exceptions.ChatNotFoundException;
import backend.academy.linktracker.scrapper.service.ChatService;
import backend.academy.linktracker.scrapper.service.LinkService;
import backend.academy.linktracker.scrapper.service.LinksCacheService;
import backend.academy.linktracker.scrapper.service.MetricsService;
import io.micrometer.core.instrument.Timer;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ScrapperController {

    private final LinkService linkService;
    private final ChatService chatService;
    private final LinksCacheService linksCacheService;
    private final MetricsService metricsService;

    @GetMapping("/links")
    public ResponseEntity<List<ReturningLinkResponse>> getLinks(@RequestHeader("Tg-Chat-Id") Long chatId) {
        metricsService.incrementApiRequests("get_links");
        Timer.Sample sample = metricsService.startRequestDuration("database", "link_repository");

        log.atInfo()
                .setMessage("Получение ссылок для чата")
                .addKeyValue("chatId", chatId)
                .log();
        validateChatExists(chatId);

        List<ReturningLinkResponse> links = linkService.listLinks(chatId);
        linksCacheService.put(chatId, links);

        metricsService.stopRequestDuration(sample, "database", "link_repository");

        log.atInfo()
                .setMessage("Возвращено ссылок для чата")
                .addKeyValue("chatId", chatId)
                .addKeyValue("linksCount", links.size())
                .log();

        return ResponseEntity.ok(links);
    }

    @PostMapping("/links")
    public ResponseEntity<ReturningLinkResponse> trackLink(
            @RequestHeader("Tg-Chat-Id") Long chatId, @Valid @RequestBody TrackLinkRequest request) {
        metricsService.incrementApiRequests("track_link");
        Timer.Sample sample = metricsService.startRequestDuration("database", "link_repository");

        log.atInfo()
                .setMessage("Начало отслеживания ссылки")
                .addKeyValue("chatId", chatId)
                .addKeyValue("link", request.link())
                .log();
        validateChatExists(chatId);

        TrackLinkRequest requestWithChatId = new TrackLinkRequest(chatId, request.link(), request.tags());
        ReturningLinkResponse response = linkService.trackLink(requestWithChatId);

        linksCacheService.evict(chatId);
        metricsService.stopRequestDuration(sample, "database", "link_repository");

        log.atInfo()
                .setMessage("Ссылка добавлена для отслеживания, кэш инвалидирован")
                .addKeyValue("chatId", chatId)
                .addKeyValue("link", request.link())
                .log();

        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/links")
    public ResponseEntity<ReturningLinkResponse> untrackLink(
            @RequestHeader("Tg-Chat-Id") Long chatId, @Valid @RequestBody UntrackLinkRequest request) {
        metricsService.incrementApiRequests("untrack_link");
        Timer.Sample sample = metricsService.startRequestDuration("database", "link_repository");

        log.atInfo()
                .setMessage("Прекращение отслеживания ссылки")
                .addKeyValue("chatId", chatId)
                .addKeyValue("link", request.link())
                .log();
        validateChatExists(chatId);

        UntrackLinkRequest requestWithChatId = new UntrackLinkRequest(chatId, request.link());
        ReturningLinkResponse response = linkService.untrackLink(requestWithChatId);

        linksCacheService.evict(chatId);
        metricsService.stopRequestDuration(sample, "database", "link_repository");

        log.atInfo()
                .setMessage("Отслеживание ссылки прекращено, кэш инвалидирован")
                .addKeyValue("chatId", chatId)
                .addKeyValue("link", request.link())
                .log();

        return ResponseEntity.ok(response);
    }

    @PostMapping("/tg-chat/{id}")
    public ResponseEntity<Void> registerChat(@PathVariable Long id) {
        metricsService.incrementApiRequests("register_chat");
        log.info("Регистрация чата {}", id);
        chatService.register(id);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/tg-chat/{id}")
    public ResponseEntity<Void> deleteChat(@PathVariable Long id) {
        metricsService.incrementApiRequests("delete_chat");
        log.info("Удаление чата {}", id);
        chatService.delete(id);
        linksCacheService.evict(id);
        return ResponseEntity.ok().build();
    }

    private void validateChatExists(Long chatId) {
        if (!chatService.chatExists(chatId)) {
            throw new ChatNotFoundException(chatId.toString());
        }
    }
}
