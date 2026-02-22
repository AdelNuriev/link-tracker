package backend.academy.linktracker.bot.service;

import backend.academy.linktracker.bot.properties.CommandType;
import java.util.Arrays;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class TelegramBotCommandService {

    public String handleCommand(String command) {
        log.debug("Обработка команды: {}", command);

        String trimmedCommand = command.toLowerCase().trim();

        return Arrays.stream(CommandType.values())
                .filter(type -> type.getCommandSyntax().equals(trimmedCommand))
                .findFirst()
                .map(CommandType::getCommandMessage)
                .orElse(String.format(
                        "Неизвестная команда '%s'. Воспользуйтесь /help, чтобы узнать доступные команды", command));
    }
}
