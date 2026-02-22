package backend.academy.linktracker.bot.properties;

import backend.academy.linktracker.bot.utils.CommandTypesUtil;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum CommandType {
    START("START", "Запуск бота", "/start", "Добро пожаловать!"),
    HELP("HELP", "Доступные комманды", "/help", null);

    private final String commandName;
    private final String description;
    private final String commandSyntax;
    private final String commandMessage;

    public String getCommandMessage() {
        if (this == HELP) {
            return "Доступны следующие команды: \n" + CommandTypesUtil.getAllCommands();
        }
        return commandMessage;
    }
}
