package backend.academy.linktracker.bot.command;

import backend.academy.linktracker.bot.model.BotState;
import backend.academy.linktracker.bot.service.UserStateService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TrackCommand implements BotCommand {

    private final UserStateService userStateService;

    @Override
    public String getCommandSyntax() {
        return "/track";
    }

    @Override
    public boolean supports(String command) {
        return "/track".equalsIgnoreCase(command);
    }

    @Override
    public String execute(Long chatId, String args) {
        userStateService.setState(chatId, BotState.AWAITING_LINK_FOR_TRACK);
        return "Отправьте ссылку, которую хотите отслеживать:\n"
                + "Например: https://github.com/username/repo или https://stackoverflow.com/questions/12345\n"
                + "Или отправьте /cancel для отмены.";
    }
}
