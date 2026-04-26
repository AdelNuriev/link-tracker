package backend.academy.linktracker.bot.command;

import backend.academy.linktracker.bot.service.UserStateService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CancelCommand implements BotCommand {

    private final UserStateService userStateService;

    @Override
    public String getCommandSyntax() {
        return "/cancel";
    }

    @Override
    public boolean supports(String command) {
        return "/cancel".equalsIgnoreCase(command);
    }

    @Override
    public String execute(Long chatId, String args) {
        if (userStateService.isAwaitingInput(chatId)) {
            userStateService.resetState(chatId);
            return "Операция отменена.";
        }
        return "Нет активной операции для отмены.";
    }
}
