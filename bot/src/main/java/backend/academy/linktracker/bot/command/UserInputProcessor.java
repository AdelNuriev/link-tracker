package backend.academy.linktracker.bot.command;

import backend.academy.linktracker.bot.dto.TrackLinkRequest;
import backend.academy.linktracker.bot.exceptions.LinkAlreadyExistsException;
import backend.academy.linktracker.bot.formatters.TagFormatter;
import backend.academy.linktracker.bot.formatters.UrlFormatter;
import backend.academy.linktracker.bot.model.BotState;
import backend.academy.linktracker.bot.model.UserSession;
import backend.academy.linktracker.bot.model.ValidationResult;
import backend.academy.linktracker.bot.service.LinkService;
import backend.academy.linktracker.bot.service.UserStateService;
import backend.academy.linktracker.bot.service.ValidationService;
import jakarta.validation.ValidationException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class UserInputProcessor {

    private final UserStateService userStateService;
    private final LinkService linkService;
    private final ValidationService validationService;
    private final UrlFormatter urlFormatter;
    private final TagFormatter tagFormatter;

    public String processInput(Long chatId, String message) {
        if (message.equalsIgnoreCase("/cancel")) {
            userStateService.resetState(chatId);
            return "Операция отменена.";
        }

        UserSession session = userStateService.getState(chatId);
        return switch (session.getState()) {
            case AWAITING_LINK_FOR_TRACK -> handleLinkInput(chatId, message);
            case AWAITING_TAGS_FOR_TRACK -> handleTagsInput(chatId, message, session.getPendingLink());
            default -> {
                userStateService.resetState(chatId);
                yield "Что-то пошло не так. Попробуйте снова.";
            }
        };
    }

    private String handleLinkInput(Long chatId, String rawLink) {
        String normalizedLink = urlFormatter.normalize(rawLink);
        ValidationResult validation =
                validationService.validateWithDetails(new TrackLinkRequest(chatId, normalizedLink, null));

        if (validation.isInvalid()) {
            return "Некорректная ссылка. Пожалуйста, отправьте валидный URL или /cancel для отмены.";
        }

        boolean alreadyTracked = linkService.getAllLinks(chatId).stream()
                .anyMatch(link -> link.url().equals(normalizedLink));

        if (alreadyTracked) {
            userStateService.resetState(chatId);
            return "Ссылка уже отслеживается: " + normalizedLink;
        }

        userStateService.setPendingLink(chatId, normalizedLink);
        userStateService.setState(chatId, BotState.AWAITING_TAGS_FOR_TRACK);

        return "Ссылка принята: " + normalizedLink + "\n"
                + "Теперь введите теги через запятую (или отправьте /skip, чтобы пропустить):\n"
                + "Пример: работа, важное, баг";
    }

    private String handleTagsInput(Long chatId, String tagsInput, String link) {
        if ("/skip".equalsIgnoreCase(tagsInput)) {
            return completeTracking(chatId, link, List.of());
        }

        List<String> tags = tagFormatter.parse(tagsInput);

        try {
            validationService.validateAndThrow(new TrackLinkRequest(chatId, link, tags));
            linkService.trackLink(chatId, link, tags);
            userStateService.resetState(chatId);
            return "Ссылка успешно добавлена для отслеживания: " + link + " (" + tagFormatter.format(tags) + ")";
        } catch (ValidationException e) {
            return "Ошибка валидации тегов: " + e.getMessage() + "\n"
                    + "Теги должны содержать только буквы, цифры и символы _-\n"
                    + "Или отправьте /skip, чтобы пропустить добавление тегов";
        } catch (LinkAlreadyExistsException e) {
            userStateService.resetState(chatId);
            return "Ссылка уже отслеживается: " + link;
        } catch (Exception e) {
            log.error("Ошибка при добавлении ссылки {} для чата {}", link, chatId, e);
            userStateService.resetState(chatId);
            return "Ошибка при добавлении ссылки. Попробуйте позже.";
        }
    }

    private String completeTracking(Long chatId, String link, List<String> tags) {
        try {
            validationService.validateAndThrow(new TrackLinkRequest(chatId, link, tags));
            linkService.trackLink(chatId, link, tags);
            userStateService.resetState(chatId);
            return "Ссылка успешно добавлена для отслеживания: " + link + (tags.isEmpty() ? " (без тегов)" : "");
        } catch (ValidationException e) {
            return "Ошибка валидации: " + e.getMessage();
        } catch (LinkAlreadyExistsException e) {
            userStateService.resetState(chatId);
            return "Ссылка уже отслеживается: " + link;
        } catch (Exception e) {
            log.error("Ошибка при добавлении ссылки {} для чата {}", link, chatId, e);
            userStateService.resetState(chatId);
            return "Ошибка при добавлении ссылки. Попробуйте позже.";
        }
    }
}
