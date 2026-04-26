package backend.academy.linktracker.bot.exceptions;

import java.io.Serial;

public class LinkAlreadyExistsException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = 1L;

    public LinkAlreadyExistsException(String link) {
        super("Ссылка уже существует: " + link);
    }
}
