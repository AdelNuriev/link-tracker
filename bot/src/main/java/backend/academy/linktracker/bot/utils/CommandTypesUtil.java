package backend.academy.linktracker.bot.utils;

import backend.academy.linktracker.bot.properties.CommandType;
import com.pengrad.telegrambot.model.BotCommand;
import lombok.experimental.UtilityClass;

@UtilityClass
public class CommandTypesUtil {

    public static BotCommand[] fromTypeToBotCommand() {
        CommandType[] types = CommandType.values();
        BotCommand[] botCommands = new BotCommand[types.length];
        for (int i = 0; i < botCommands.length; i++) {
            botCommands[i] = new BotCommand(types[i].getCommandSyntax(), types[i].getDescription());
        }

        return botCommands;
    }

    public static String getAllCommands() {
        StringBuilder CommandList = new StringBuilder();
        for (CommandType type : CommandType.values()) {
            CommandList.append("•").append(type.getCommandSyntax()).append("\n");
        }
        return CommandList.toString();
    }
}
