package backend.academy.linktracker.bot.command;

public interface BotCommand {
    String getCommandSyntax();

    boolean supports(String command);

    String execute(Long chatId, String args);
}
