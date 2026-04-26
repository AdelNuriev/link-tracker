package backend.academy.linktracker.scrapper.exceptions;

public class ScrapperException extends RuntimeException {
    public ScrapperException(String message) {
        super(message);
    }

    public ScrapperException(String message, Throwable cause) {
        super(message, cause);
    }
}
