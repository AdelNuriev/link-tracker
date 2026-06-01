package backend.academy.linktracker.bot.service;

import backend.academy.linktracker.bot.command.BotCommand;
import backend.academy.linktracker.bot.command.UserInputProcessor;
import io.micrometer.core.instrument.Timer;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class TelegramBotCommandDispatcher {

    private final Map<String, BotCommand> commandMap;
    private final UserInputProcessor userInputProcessor;
    private final UserStateService userStateService;
    private final BotMetricsService botMetricsService;

    public TelegramBotCommandDispatcher(
            List<BotCommand> commands,
            UserInputProcessor userInputProcessor,
            UserStateService userStateService,
            BotMetricsService botMetricsService) {
        this.commandMap = commands.stream().collect(Collectors.toMap(BotCommand::getCommandSyntax, cmd -> cmd));
        this.userInputProcessor = userInputProcessor;
        this.userStateService = userStateService;
        this.botMetricsService = botMetricsService;
    }

    public String dispatch(Long chatId, String message) {
        log.debug("Обработка сообщения от чата {}: {}", chatId, message);

        String command = extractCommand(message);
        botMetricsService.incrementCommand(command);
        Timer.Sample sample = botMetricsService.startCommandDuration("bot_command", command);

        String response;

        if (userStateService.isAwaitingInput(chatId)) {
            response = userInputProcessor.processInput(chatId, message);
        } else {
            BotCommand handler = commandMap.get(command);
            if (handler != null) {
                response = handler.execute(chatId, extractArgs(message));
            } else {
                log.debug("Неизвестная команда от чата {}: {}", chatId, command);
                response = "Неизвестная команда. Воспользуйтесь /help, чтобы узнать доступные команды";
            }
        }

        botMetricsService.stopCommandDuration(sample, "bot_command", command);
        return response;
    }

    private String extractCommand(String message) {
        return message.trim().split("\\s+")[0];
    }

    private String extractArgs(String message) {
        String[] parts = message.trim().split("\\s+", 2);
        return parts.length > 1 ? parts[1] : null;
    }
}
