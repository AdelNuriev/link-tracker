package backend.academy.linktracker.bot.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum CommandType {
    START("START", "Запуск бота", "/start"),
    TRACK("TRACK", "Начать отслеживание ссылки", "/track"),
    UNTRACK("UNTRACK", "Прекратить отслеживание ссылки", "/untrack"),
    LIST("LIST", "Список отслеживаемых ссылок", "/list"),
    HELP("HELP", "Список доступных команд", "/help"),
    CANCEL("CANCEL", "Отменить текущую операцию", "/cancel"),
    SKIP("SKIP", "Пропустить добавление тегов", "/skip");

    private final String commandName;
    private final String description;
    private final String commandSyntax;
}
