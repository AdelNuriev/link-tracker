package backend.academy.linktracker.bot.command;

import backend.academy.linktracker.bot.dto.UntrackLinkRequest;
import backend.academy.linktracker.bot.exceptions.LinkNotFoundException;
import backend.academy.linktracker.bot.formatters.UrlFormatter;
import backend.academy.linktracker.bot.model.ValidationResult;
import backend.academy.linktracker.bot.service.LinkService;
import backend.academy.linktracker.bot.service.ValidationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class UntrackCommand implements BotCommand {

    private final LinkService linkService;
    private final ValidationService validationService;
    private final UrlFormatter urlFormatter;

    @Override
    public String getCommandSyntax() {
        return "/untrack";
    }

    @Override
    public boolean supports(String command) {
        return "/untrack".equalsIgnoreCase(command);
    }

    @Override
    public String execute(Long chatId, String args) {
        if (args == null || args.isBlank()) {
            return "Использование: /untrack <ссылка>";
        }

        String url = urlFormatter.normalize(args);
        ValidationResult validationResult = validationService.validateWithDetails(new UntrackLinkRequest(chatId, url));

        if (validationResult.isInvalid()) {
            return "Некорректная ссылка: " + validationResult.getMessage();
        }

        try {
            linkService.untrackLink(chatId, url);
            return "Ссылка удалена: " + url;
        } catch (LinkNotFoundException e) {
            return "Эта ссылка не отслеживается: " + url;
        } catch (Exception e) {
            log.error("Ошибка при удалении ссылки {} для чата {}", url, chatId, e);
            return "Ошибка при удалении ссылки. Попробуйте позже.";
        }
    }
}
