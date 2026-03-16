package backend.academy.linktracker.bot.exceptions;

public class LinkAlreadyExistsException extends RuntimeException {
    public LinkAlreadyExistsException(String link) {
        super("Link already exists" + link);
    }
}
