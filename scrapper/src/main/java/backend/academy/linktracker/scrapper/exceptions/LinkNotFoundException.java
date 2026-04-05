package backend.academy.linktracker.scrapper.exceptions;

import java.io.Serial;

public class LinkNotFoundException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = 1L;

    public LinkNotFoundException(String message) {
        super("Ссылка не найдена " + message);
    }
}
