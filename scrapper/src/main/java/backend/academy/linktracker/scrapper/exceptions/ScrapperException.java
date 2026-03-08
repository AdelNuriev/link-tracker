package backend.academy.linktracker.scrapper.exceptions;

public class ScrapperException extends RuntimeException {
    public ScrapperException(String message) {
        super("Problems in Scrapper service: " + message);
    }

    public ScrapperException(String message, Throwable cause) {
        super("Problems in Scrapper service: " + message, cause);
    }
}
