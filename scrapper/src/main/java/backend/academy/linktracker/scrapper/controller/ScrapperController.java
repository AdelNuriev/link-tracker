package backend.academy.linktracker.scrapper.controller;

import backend.academy.linktracker.scrapper.dto.service.ReturningLinkResponse;
import backend.academy.linktracker.scrapper.dto.service.TrackLinkRequest;
import backend.academy.linktracker.scrapper.dto.service.UntrackLinkRequest;
import backend.academy.linktracker.scrapper.exceptions.LinkAlreadyExistsException;
import backend.academy.linktracker.scrapper.exceptions.LinkNotFoundException;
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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ScrapperController {

    private final LinkService linkService;

    @GetMapping("/links")
    public ResponseEntity<List<ReturningLinkResponse>> getLinks() {
        log.info("Getting links");
        List<ReturningLinkResponse> links = linkService.listLinks();
        log.info("Returning {} links", links.size());
        return ResponseEntity.ok(links);
    }

    @PostMapping("/links")
    public ResponseEntity<ReturningLinkResponse> trackLink(@Valid @RequestBody TrackLinkRequest request) {
        log.info("Adding link {}", request.link());
        ReturningLinkResponse response = linkService.trackLink(request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/links")
    public ResponseEntity<ReturningLinkResponse> untrackLink(@Valid @RequestBody UntrackLinkRequest request) {
        log.info("Removing link {}", request.link());
        ReturningLinkResponse response = linkService.untrackLink(request);
        return ResponseEntity.ok(response);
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
