package backend.academy.linktracker.bot.command;

import backend.academy.linktracker.bot.model.CommandType;
import java.util.Arrays;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class HelpCommand implements BotCommand {

    @Override
    public String getCommandSyntax() {
        return "/help";
    }

    @Override
    public boolean supports(String command) {
        return "/help".equalsIgnoreCase(command);
    }

    @Override
    public String execute(Long chatId, String args) {
        String commands = Arrays.stream(CommandType.values())
                .map(cmd -> "• " + cmd.getCommandSyntax() + " - " + cmd.getDescription())
                .collect(Collectors.joining("\n"));

        return commands + "\n\nКак работать с ботом:\n" +
               "1. /track - начать добавление ссылки (в диалоговом режиме)\n" +
               "2. /untrack <ссылка> - удалить ссылку\n" +
               "3. /list [тег] - показать все ссылки или отфильтрованные по тегу\n" +
               "4. /skip - пропустить добавление тегов при добавлении ссылки\n" +
               "5. /cancel - отменить добавление ссылки";
    }
}
