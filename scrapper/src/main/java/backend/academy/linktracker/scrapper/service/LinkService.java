package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.dto.service.ReturningLinkResponse;
import backend.academy.linktracker.scrapper.dto.service.TrackLinkRequest;
import backend.academy.linktracker.scrapper.dto.service.UntrackLinkRequest;
import backend.academy.linktracker.scrapper.exceptions.ChatNotFoundException;
import backend.academy.linktracker.scrapper.exceptions.LinkAlreadyExistsException;
import backend.academy.linktracker.scrapper.exceptions.LinkNotExistsOrInaccessibleException;
import backend.academy.linktracker.scrapper.exceptions.LinkNotFoundException;
import backend.academy.linktracker.scrapper.exceptions.UnsupportedLinkException;
import backend.academy.linktracker.scrapper.model.Chat;
import backend.academy.linktracker.scrapper.model.Link;
import backend.academy.linktracker.scrapper.model.ValidationResult;
import backend.academy.linktracker.scrapper.repository.orm.ChatRepository;
import backend.academy.linktracker.scrapper.repository.orm.LinkRepository;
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
    private final LinkValidationService validationService;
    private final LinkCheckerService linkCheckerService;
    private final AtomicLong linkIdGenerator = new AtomicLong(1);

    public ReturningLinkResponse trackLink(TrackLinkRequest request) {
        log.atInfo()
                .setMessage("Начало отслеживания ссылки")
                .addKeyValue("link", request.link())
                .addKeyValue("chatId", request.chatId())
                .log();

        ValidationResult validationResult = validationService.validateLink(request.link());

        if (!validationResult.isValid()) {
            log.atWarn()
                    .setMessage("Не валидный формат ссылки")
                    .addKeyValue("link", request.link())
                    .log();
            throw new UnsupportedLinkException(request.link());
        }

        if (!linkCheckerService.doesLinkExists(request.link())) {
            log.atWarn()
                    .setMessage("Ссылка не существует или недоступна")
                    .addKeyValue("link", request.link())
                    .log();
            throw new LinkNotExistsOrInaccessibleException(request.link());
        }

        Chat chat = chatRepository
                .findByIdWithLinks(request.chatId())
                .orElseThrow(() -> new ChatNotFoundException(request.chatId().toString()));

        boolean alreadyTracked =
                chat.getLinks().stream().anyMatch(link -> link.getUrl().equals(request.link()));

        if (alreadyTracked) {
            throw new LinkAlreadyExistsException("Ссылка уже отслеживается: " + request.link());
        }

        Optional<Link> existingLink = linkRepository.findByUrl(request.link());
        Link link;

        if (existingLink.isPresent()) {
            link = existingLink.orElseThrow();
            if (request.tags() != null) {
                link.setTags(request.tags());
            }
            linkRepository.save(link);
        } else {
            List<String> tags = request.tags() != null ? request.tags() : new ArrayList<>();
            link = new Link();
            link.setId(linkIdGenerator.getAndIncrement());
            link.setUrl(request.link());
            link.setType(validationResult.getType());
            link.setTags(tags);
            link.setCheckedAt(OffsetDateTime.now());
            link.setUpdatedAt(OffsetDateTime.now());
            linkRepository.save(link);
            linkRepository.save(link);
        }

        List<Link> chatLinks = new ArrayList<>(chat.getLinks());
        chatLinks.add(link);
        chat.setLinks(chatLinks);

        updateChatInRepository(chat);

        log.atInfo()
                .setMessage("Операция отслеживания успешно прошла для")
                .addKeyValue("link", request.link())
                .addKeyValue("chatId", request.chatId())
                .log();
        return new ReturningLinkResponse(link.getId(), link.getUrl(), link.getTags());
    }

    public ReturningLinkResponse untrackLink(UntrackLinkRequest request) {
        log.atInfo()
                .setMessage("Начало прекращения отслеживания ссылки")
                .addKeyValue("link", request.link())
                .addKeyValue("chatId", request.chatId())
                .log();

        Chat chat = chatRepository
                .findById(request.chatId())
                .orElseThrow(() -> new ChatNotFoundException(request.chatId().toString()));

        Link linkToRemove = chat.getLinks().stream()
                .filter(link -> link.getUrl().equals(request.link()))
                .findFirst()
                .orElseThrow(() -> new LinkNotFoundException(request.link()));

        List<Link> updatedLinks = new ArrayList<>(chat.getLinks());
        updatedLinks.remove(linkToRemove);
        chat.setLinks(updatedLinks);

        updateChatInRepository(chat);

        boolean linkUsedByOtherChats = chatRepository.findAll().stream().anyMatch(c -> c.getLinks().stream()
                .anyMatch(link -> link.getUrl().equals(request.link())));

        if (!linkUsedByOtherChats) {
            linkRepository.delete(linkToRemove);
            log.atInfo()
                    .setMessage("В репозитории больше нет ссылки")
                    .addKeyValue("link", request.link())
                    .log();
        }

        log.atInfo()
                .setMessage("Операция прекращения отслеживания успешно прошла для")
                .addKeyValue("link", request.link())
                .addKeyValue("chatId", request.chatId())
                .log();
        return new ReturningLinkResponse(linkToRemove.getId(), linkToRemove.getUrl(), linkToRemove.getTags());
    }

    public List<ReturningLinkResponse> listLinks(Long chatId) {
        log.atInfo()
                .setMessage("Начало поиска ссылок для чата с номером")
                .addKeyValue("chatId", chatId)
                .log();

        Optional<Chat> chatOpt = chatRepository.findByIdWithLinks(chatId);
        if (chatOpt.isEmpty()) {
            log.atDebug()
                    .setMessage("Не найдено: ")
                    .addKeyValue("chatId", chatId)
                    .log();
            return List.of();
        }

        Chat chat = chatOpt.orElseThrow();
        List<ReturningLinkResponse> returningLinks = new ArrayList<>();

        for (Link link : chat.getLinks()) {
            returningLinks.add(new ReturningLinkResponse(link.getId(), link.getUrl(), link.getTags()));
        }

        log.atInfo()
                .setMessage("Возвращено ссылок для чата")
                .addKeyValue("count", returningLinks.size())
                .addKeyValue("chatId", chatId)
                .log();
        return returningLinks;
    }

    private void updateChatInRepository(Chat chat) {
        chatRepository.findAll().removeIf(c -> c.getId().equals(chat.getId()));
        chatRepository.save(chat);
    }
}
