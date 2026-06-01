package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.dto.service.ReturningLinkResponse;
import backend.academy.linktracker.scrapper.dto.service.TrackLinkRequest;
import backend.academy.linktracker.scrapper.dto.service.UntrackLinkRequest;
import backend.academy.linktracker.scrapper.exceptions.*;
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
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class LinkService {

    private final LinkRepository linkRepository;
    private final ChatRepository chatRepository;
    private final LinkValidationService validationService;
    private final LinkCheckerService linkCheckerService;
    private final MetricsService metricsService;
    private final AtomicLong linkIdGenerator = new AtomicLong(1);

    @Transactional
    public ReturningLinkResponse trackLink(TrackLinkRequest request) {
        log.atInfo()
                .setMessage("Начало отслеживания ссылки")
                .addKeyValue("link", request.link())
                .addKeyValue("chatId", request.chatId())
                .log();

        ValidationResult validationResult = validationService.validateLink(request.link());

        if (!validationResult.isValid()) {
            log.atWarn()
                    .setMessage("Невалидный формат ссылки")
                    .addKeyValue("link", request.link())
                    .log();
            throw new UnsupportedLinkException(request.link());
        }

        if (!linkCheckerService.doesLinkExist(request.link())) {
            log.atWarn()
                    .setMessage("Ссылка не существует или недоступна")
                    .addKeyValue("link", request.link())
                    .log();
            throw new LinkNotExistsOrInaccessibleException(request.link());
        }

        Chat chat = chatRepository.findByIdWithLinks(request.chatId()).orElseThrow(() -> {
            log.atError()
                    .setMessage("Чат не найден при отслеживании ссылки")
                    .addKeyValue("chatId", request.chatId())
                    .log();
            return new ChatNotFoundException(request.chatId().toString());
        });

        boolean alreadyTracked =
                chat.getLinks().stream().anyMatch(link -> link.getUrl().equals(request.link()));

        if (alreadyTracked) {
            log.atWarn()
                    .setMessage("Ссылка уже отслеживается")
                    .addKeyValue("link", request.link())
                    .addKeyValue("chatId", request.chatId())
                    .log();
            throw new LinkAlreadyExistsException("Ссылка уже отслеживается: " + request.link());
        }

        Optional<Link> existingLink = linkRepository.findByUrl(request.link());
        Link link;

        if (existingLink.isPresent()) {
            link = existingLink.get();
            if (request.tags() != null) {
                link.setTags(request.tags());
            }
            log.atDebug()
                    .setMessage("Существующая ссылка найдена")
                    .addKeyValue("linkId", link.getId())
                    .addKeyValue("url", request.link())
                    .log();
        } else {
            List<String> tags = request.tags() != null ? request.tags() : new ArrayList<>();
            link = new Link();
            link.setId(linkIdGenerator.getAndIncrement());
            link.setUrl(request.link());
            link.setType(validationResult.getType());
            link.setTags(tags);
            link.setCheckedAt(OffsetDateTime.now());
            link.setUpdatedAt(OffsetDateTime.now());
            log.atDebug()
                    .setMessage("Создана новая ссылка")
                    .addKeyValue("linkId", link.getId())
                    .addKeyValue("url", request.link())
                    .log();
        }

        linkRepository.save(link);

        List<Link> chatLinks = new ArrayList<>(chat.getLinks());
        chatLinks.add(link);
        chat.setLinks(chatLinks);

        updateChatInRepository(chat);

        updateMetrics();

        log.atInfo()
                .setMessage("Отслеживание ссылки успешно завершено")
                .addKeyValue("link", request.link())
                .addKeyValue("chatId", request.chatId())
                .addKeyValue("linkId", link.getId())
                .log();

        return new ReturningLinkResponse(link.getId(), link.getUrl(), link.getTags());
    }

    @Transactional
    public ReturningLinkResponse untrackLink(UntrackLinkRequest request) {
        log.atInfo()
                .setMessage("Начало прекращения отслеживания ссылки")
                .addKeyValue("link", request.link())
                .addKeyValue("chatId", request.chatId())
                .log();

        Chat chat = chatRepository.findById(request.chatId()).orElseThrow(() -> {
            log.atError()
                    .setMessage("Чат не найден при прекращении отслеживания")
                    .addKeyValue("chatId", request.chatId())
                    .log();
            return new ChatNotFoundException(request.chatId().toString());
        });

        Link linkToRemove = chat.getLinks().stream()
                .filter(link -> link.getUrl().equals(request.link()))
                .findFirst()
                .orElseThrow(() -> {
                    log.atWarn()
                            .setMessage("Ссылка не найдена для прекращения отслеживания")
                            .addKeyValue("link", request.link())
                            .addKeyValue("chatId", request.chatId())
                            .log();
                    return new LinkNotFoundException(request.link());
                });

        List<Link> updatedLinks = new ArrayList<>(chat.getLinks());
        updatedLinks.remove(linkToRemove);
        chat.setLinks(updatedLinks);

        updateChatInRepository(chat);

        boolean linkUsedByOtherChats = chatRepository.findAll().stream().anyMatch(c -> c.getLinks().stream()
                .anyMatch(link -> link.getUrl().equals(request.link())));

        if (!linkUsedByOtherChats) {
            linkRepository.delete(linkToRemove);
            log.atInfo()
                    .setMessage("Ссылка удалена из репозитория")
                    .addKeyValue("link", request.link())
                    .log();
        }

        updateMetrics();

        log.atInfo()
                .setMessage("Прекращение отслеживания ссылки успешно завершено")
                .addKeyValue("link", request.link())
                .addKeyValue("chatId", request.chatId())
                .log();

        return new ReturningLinkResponse(linkToRemove.getId(), linkToRemove.getUrl(), linkToRemove.getTags());
    }

    public List<ReturningLinkResponse> listLinks(Long chatId) {
        log.atInfo()
                .setMessage("Получение списка ссылок для чата")
                .addKeyValue("chatId", chatId)
                .log();

        Optional<Chat> chatOpt = chatRepository.findByIdWithLinks(chatId);
        if (chatOpt.isEmpty()) {
            log.atDebug()
                    .setMessage("Чат не найден, возвращен пустой список")
                    .addKeyValue("chatId", chatId)
                    .log();
            return List.of();
        }

        Chat chat = chatOpt.get();
        List<ReturningLinkResponse> returningLinks = new ArrayList<>();

        for (Link link : chat.getLinks()) {
            returningLinks.add(new ReturningLinkResponse(link.getId(), link.getUrl(), link.getTags()));
        }

        updateMetrics();

        log.atInfo()
                .setMessage("Список ссылок успешно получен")
                .addKeyValue("chatId", chatId)
                .addKeyValue("count", returningLinks.size())
                .log();

        return returningLinks;
    }

    private void updateChatInRepository(Chat chat) {
        chatRepository.findAll().removeIf(c -> c.getId().equals(chat.getId()));
        chatRepository.save(chat);
    }

    private void updateMetrics() {
        List<Link> allLinks = linkRepository.findAll();
        long githubCount = allLinks.stream()
                .filter(link -> link.getUrl().contains("github.com"))
                .count();
        long stackoverflowCount = allLinks.stream()
                .filter(link -> link.getUrl().contains("stackoverflow.com"))
                .count();

        metricsService.updateLinksOnTrack("github", githubCount);
        metricsService.updateLinksOnTrack("stackoverflow", stackoverflowCount);
    }
}
