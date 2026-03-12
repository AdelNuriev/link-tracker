package backend.academy.linktracker.scrapper.controller;

import backend.academy.linktracker.scrapper.dto.service.ReturningLinkResponse;
import backend.academy.linktracker.scrapper.dto.service.TrackLinkRequest;
import backend.academy.linktracker.scrapper.dto.service.UntrackLinkRequest;
import backend.academy.linktracker.scrapper.exceptions.ChatNotFoundException;
import backend.academy.linktracker.scrapper.exceptions.LinkAlreadyExistsException;
import backend.academy.linktracker.scrapper.exceptions.LinkNotFoundException;
import backend.academy.linktracker.scrapper.service.ChatService;
import backend.academy.linktracker.scrapper.service.LinkService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ScrapperController {

    private final LinkService linkService;
    private final ChatService chatService;

    @GetMapping("/links")
    public ResponseEntity<List<ReturningLinkResponse>> getLinks(@RequestParam Long chatId) {
        log.info("Getting links for chat: {}", chatId);

        if (!chatService.chatExists(chatId)) {
            throw new ChatNotFoundException("Chat not found: " + chatId);
        }

        List<ReturningLinkResponse> links = linkService.listLinks(chatId);
        log.info("Returning {} links for chat {}", links.size(), chatId);
        return ResponseEntity.ok(links);
    }

    @PostMapping("/links")
    public ResponseEntity<ReturningLinkResponse> trackLink(@Valid @RequestBody TrackLinkRequest request) {
        log.info("Adding link {} for chat {}", request.link(), request.chatId());

        if (!chatService.chatExists(request.chatId())) {
            throw new ChatNotFoundException("Chat not found: " + request.chatId());
        }

        ReturningLinkResponse response = linkService.trackLink(request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/links")
    public ResponseEntity<ReturningLinkResponse> untrackLink(@Valid @RequestBody UntrackLinkRequest request) {
        log.info("Removing link {} for chat {}", request.link(), request.chatId());

        if (!chatService.chatExists(request.chatId())) {
            throw new ChatNotFoundException("Chat not found: " + request.chatId());
        }

        ReturningLinkResponse response = linkService.untrackLink(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/tg-chat/{id}")
    public ResponseEntity<Void> registerChat(@PathVariable Long id) {
        log.info("Registering chat: {}", id);
        chatService.register(id);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/tg-chat/{id}")
    public ResponseEntity<Void> deleteChat(@PathVariable Long id) {
        log.info("Deleting chat: {}", id);
        chatService.delete(id);
        return ResponseEntity.ok().build();
    }

    @ExceptionHandler(ChatNotFoundException.class)
    public ResponseEntity<String> handleChatNotFound(ChatNotFoundException e) {
        log.error("Chat not found", e);
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
    }

    @ExceptionHandler(LinkNotFoundException.class)
    public ResponseEntity<String> handleLinkNotFound(LinkNotFoundException e) {
        log.error("Link not found", e);
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
    }

    @ExceptionHandler(LinkAlreadyExistsException.class)
    public ResponseEntity<String> handleLinkAlreadyExists(LinkAlreadyExistsException e) {
        log.error("Link already exists", e);
        return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<String> handleGenericException(Exception e) {
        log.error("Unexpected error", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Internal server error");
    }
}
