package backend.academy.linktracker.scrapper.controller;

import backend.academy.linktracker.scrapper.dto.service.ReturningLinkResponse;
import backend.academy.linktracker.scrapper.dto.service.TrackLinkRequest;
import backend.academy.linktracker.scrapper.dto.service.UntrackLinkRequest;
import backend.academy.linktracker.scrapper.exceptions.ChatNotFoundException;
import backend.academy.linktracker.scrapper.service.ChatService;
import backend.academy.linktracker.scrapper.service.LinkService;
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

    @GetMapping("/links")
    public ResponseEntity<List<ReturningLinkResponse>> getLinks(@RequestParam Long chatId) {
        log.info("Получение ссылок для чата {}", chatId);
        validateChatExists(chatId);
        List<ReturningLinkResponse> links = linkService.listLinks(chatId);
        log.info("Возвращено {} ссылок для чата {}", links.size(), chatId);
        return ResponseEntity.ok(links);
    }

    @PostMapping("/links")
    public ResponseEntity<ReturningLinkResponse> trackLink(@Valid @RequestBody TrackLinkRequest request) {
        log.info("Начало отслеживания ссылки {} для чата {}", request.link(), request.chatId());
        validateChatExists(request.chatId());
        ReturningLinkResponse response = linkService.trackLink(request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/links")
    public ResponseEntity<ReturningLinkResponse> untrackLink(@Valid @RequestBody UntrackLinkRequest request) {
        log.info("Прекращение отслеживания ссылки {} для чата {}", request.link(), request.chatId());
        validateChatExists(request.chatId());
        ReturningLinkResponse response = linkService.untrackLink(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/tg-chat/{id}")
    public ResponseEntity<Void> registerChat(@PathVariable Long id) {
        log.info("Регистрация чата {}", id);
        chatService.register(id);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/tg-chat/{id}")
    public ResponseEntity<Void> deleteChat(@PathVariable Long id) {
        log.info("Удаление чата {}", id);
        chatService.delete(id);
        return ResponseEntity.ok().build();
    }

    private void validateChatExists(Long chatId) {
        if (!chatService.chatExists(chatId)) {
            throw new ChatNotFoundException(chatId.toString());
        }
    }
}
