package backend.academy.linktracker.scrapper.exceptions;

public class LinkAlreadyExistsException extends RuntimeException {
    public LinkAlreadyExistsException(String message) {
        super("Link already exists " + message);
    }

    public LinkAlreadyExistsException(String message, Throwable cause) {
        super("Link already exists " + message, cause);
    }
}
