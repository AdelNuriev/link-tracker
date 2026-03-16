package backend.academy.linktracker.bot.exceptions;

public class LinkNotFoundException extends RuntimeException {
    public LinkNotFoundException(String link) {
        super("Link not found: " + link);
    }
}
