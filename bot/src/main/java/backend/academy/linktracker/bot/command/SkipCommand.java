package backend.academy.linktracker.bot.command;

import backend.academy.linktracker.bot.dto.TrackLinkRequest;
import backend.academy.linktracker.bot.model.BotState;
import backend.academy.linktracker.bot.model.UserSession;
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
public class SkipCommand implements BotCommand {

    private final UserStateService userStateService;
    private final LinkService linkService;
    private final ValidationService validationService;

    @Override
    public String getCommandSyntax() {
        return "/skip";
    }

    @Override
    public boolean supports(String command) {
        return "/skip".equalsIgnoreCase(command);
    }

    @Override
    public String execute(Long chatId, String args) {
        UserSession session = userStateService.getState(chatId);
        if (session.getState() != BotState.AWAITING_TAGS_FOR_TRACK) {
            return "Команда /skip доступна только при добавлении тегов после отправки ссылки.\n"
                    + "Используйте /track для добавления новой ссылки.";
        }

        String link = session.getPendingLink();
        return completeTracking(chatId, link, List.of());
    }

    private String completeTracking(Long chatId, String link, List<String> tags) {
        try {
            validationService.validateAndThrow(new TrackLinkRequest(chatId, link, tags));
            linkService.trackLink(chatId, link, tags);
            userStateService.resetState(chatId);
            return "Ссылка успешно добавлена для отслеживания: " + link + (tags.isEmpty() ? " (без тегов)" : "");
        } catch (ValidationException e) {
            return "Ошибка валидации: " + e.getMessage();
        } catch (Exception e) {
            log.error("Ошибка при добавлении ссылки {} для чата {}", link, chatId, e);
            userStateService.resetState(chatId);
            return "Ошибка при добавлении ссылки. Попробуйте позже.";
        }
    }
}
