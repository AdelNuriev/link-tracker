package backend.academy.linktracker.scrapper.exceptions;

public class LinkNotFoundException extends RuntimeException {
    public LinkNotFoundException(String message) {
        super("Link not found " + message);
    }

    public LinkNotFoundException(String message, Throwable cause) {
        super("Link not found " + message, cause);
    }
}
