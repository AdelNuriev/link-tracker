package backend.academy.linktracker.scrapper.exceptions;

import java.io.Serial;

public class LinkAlreadyExistsException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = 1L;

    public LinkAlreadyExistsException(String message) {
        super("Link already exists " + message);
    }
}
