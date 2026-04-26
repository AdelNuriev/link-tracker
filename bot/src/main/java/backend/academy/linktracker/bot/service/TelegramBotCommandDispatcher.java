package backend.academy.linktracker.bot.service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import backend.academy.linktracker.bot.command.BotCommand;
import backend.academy.linktracker.bot.command.UserInputProcessor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class TelegramBotCommandDispatcher {

    private final Map<String, BotCommand> commandMap;
    private final UserInputProcessor userInputProcessor;
    private final UserStateService userStateService;

    public TelegramBotCommandDispatcher(
            List<BotCommand> commands,
            UserInputProcessor userInputProcessor,
            UserStateService userStateService) {
        this.commandMap = commands.stream()
                .collect(Collectors.toMap(
                    BotCommand::getCommandSyntax,
                        cmd -> cmd
                ));
        this.userInputProcessor = userInputProcessor;
        this.userStateService = userStateService;
    }

    public String dispatch(Long chatId, String message) {
        log.debug("Обработка сообщения от чата {}: {}", chatId, message);

        if (userStateService.isAwaitingInput(chatId)) {
            return userInputProcessor.processInput(chatId, message);
        }

        String command = extractCommand(message);
        String args = extractArgs(message);

        BotCommand handler = commandMap.get(command);
        if (handler != null) {
            return handler.execute(chatId, args);
        }

        log.debug("Неизвестная команда от чата {}: {}", chatId, command);
        return "Неизвестная команда. Воспользуйтесь /help, чтобы узнать доступные команды";
    }

    private String extractCommand(String message) {
        return message.trim().split("\\s+")[0];
    }

    private String extractArgs(String message) {
        String[] parts = message.trim().split("\\s+", 2);
        return parts.length > 1 ? parts[1] : null;
    }
}
