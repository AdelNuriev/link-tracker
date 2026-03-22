package backend.academy.linktracker.bot.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum CommandType {
    START("START", "Запуск бота", "/start"),
    TRACK("TRACK", "Отслеживание ссылки", "/track"),
    UNTRACK("UNTRACK", "Прекратить отслеживание ссылки", "/untrack"),
    LIST("LIST", "Список отслеживаемых ссылок", "/list"),
    HELP("HELP", "Доступные комманды", "/help"),
    CANCEL("CANCEL", "Отмена отслеживания", "/cancel"),
    SKIP("SKIP", "Не добавлять теги", "/skip");

    private final String commandName;
    private final String description;
    private final String commandSyntax;
}
