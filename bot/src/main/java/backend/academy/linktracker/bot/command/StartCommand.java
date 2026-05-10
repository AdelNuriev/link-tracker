package backend.academy.linktracker.bot.command;

import backend.academy.linktracker.bot.client.ScrapperClient;
import backend.academy.linktracker.bot.service.UserStateService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class StartCommand implements BotCommand {

    private final ScrapperClient scrapperClient;
    private final UserStateService userStateService;

    @Override
    public String getCommandSyntax() {
        return "/start";
    }

    @Override
    public boolean supports(String command) {
        return "/start".equalsIgnoreCase(command);
    }

    @Override
    public String execute(Long chatId, String args) {
        scrapperClient.registerChat(chatId);
        userStateService.resetState(chatId);
        return "Добро пожаловать! Я бот для отслеживания ссылок.\n"
                + "Используйте /track для добавления новой ссылки или /help для списка команд.";
    }
}
