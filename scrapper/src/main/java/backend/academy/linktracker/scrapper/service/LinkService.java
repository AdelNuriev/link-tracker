package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.dto.service.ReturningLinkResponse;
import backend.academy.linktracker.scrapper.dto.service.TrackLinkRequest;
import backend.academy.linktracker.scrapper.dto.service.UntrackLinkRequest;
import backend.academy.linktracker.scrapper.exceptions.LinkAlreadyExistsException;
import backend.academy.linktracker.scrapper.exceptions.LinkNotFoundException;
import backend.academy.linktracker.scrapper.model.Chat;
import backend.academy.linktracker.scrapper.model.Link;
import backend.academy.linktracker.scrapper.repository.ChatRepository;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class LinkService {

    private final LinkRepository linkRepository;
    private final ChatRepository chatRepository;
    private final AtomicLong linkIdGenerator = new AtomicLong(1);

    public ReturningLinkResponse trackLink(TrackLinkRequest request) {
        log.info("Tracking link {} for chat {}", request.link(), request.chatId());

        Chat chat = chatRepository.getChat(request.chatId())
            .orElseGet(() -> {
                Chat newChat = new Chat();
                newChat.setId(request.chatId());
                newChat.setTitle("Chat " + request.chatId());
                newChat.setLinks(new ArrayList<>());
                chatRepository.add(newChat);
                return newChat;
            });

        boolean alreadyTracked = chat.getLinks().stream()
            .anyMatch(link -> link.getUrl().equals(request.link()));

        if (alreadyTracked) {
            throw new LinkAlreadyExistsException("Link already exists for this chat: " + request.link());
        }

        Optional<Link> existingLink = linkRepository.getLinkByUrl(request.link());
        Link link;

        if (existingLink.isPresent()) {
            link = existingLink.get();
        } else {
            link = new Link(
                linkIdGenerator.getAndIncrement(),
                request.link(),
                request.tags(),
                OffsetDateTime.now(),
                OffsetDateTime.now()
            );
            linkRepository.add(link);
        }

        List<Link> chatLinks = new ArrayList<>(chat.getLinks());
        chatLinks.add(link);
        chat.setLinks(chatLinks);

        chatRepository.getChats().removeIf(c -> c.getId().equals(chat.getId()));
        chatRepository.add(chat);

        log.info("Link {} successfully tracked for chat {}", request.link(), request.chatId());
        return new ReturningLinkResponse(link.getId(), link.getUrl(), link.getTags());
    }

    public ReturningLinkResponse untrackLink(UntrackLinkRequest request) {
        log.info("Untracking link {} for chat {}", request.link(), request.chatId());

        Chat chat = chatRepository.getChat(request.chatId())
            .orElseThrow(() -> new LinkNotFoundException("Chat not found: " + request.chatId()));

        Link linkToRemove = chat.getLinks().stream()
            .filter(link -> link.getUrl().equals(request.link()))
            .findFirst()
            .orElseThrow(() -> new LinkNotFoundException("Link not found for this chat: " + request.link()));

        List<Link> updatedLinks = new ArrayList<>(chat.getLinks());
        updatedLinks.remove(linkToRemove);
        chat.setLinks(updatedLinks);

        chatRepository.getChats().removeIf(c -> c.getId().equals(chat.getId()));
        chatRepository.add(chat);

        boolean linkUsedByOtherChats = chatRepository.getChats().stream()
            .anyMatch(c -> c.getLinks().stream()
                .anyMatch(link -> link.getUrl().equals(request.link())));

        if (!linkUsedByOtherChats) {
            linkRepository.remove(linkToRemove);
            log.info("Link {} removed from link repository (no longer used)", request.link());
        }

        log.info("Link {} successfully untracked for chat {}", request.link(), request.chatId());
        return new ReturningLinkResponse(linkToRemove.getId(), linkToRemove.getUrl(), linkToRemove.getTags());
    }

    public List<ReturningLinkResponse> listLinks(Long chatId) {
        log.info("Listing links for chat {}", chatId);

        Optional<Chat> chatOpt = chatRepository.getChat(chatId);
        if (chatOpt.isEmpty()) {
            log.debug("Chat {} not found", chatId);
            return List.of();
        }

        Chat chat = chatOpt.get();
        List<ReturningLinkResponse> returningLinks = new ArrayList<>();

        for (Link link : chat.getLinks()) {
            returningLinks.add(new ReturningLinkResponse(link.getId(), link.getUrl(), link.getTags()));
        }

        log.info("Returning {} links for chat {}", returningLinks.size(), chatId);
        return returningLinks;
    }
}
