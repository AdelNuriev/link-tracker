package backend.academy.linktracker.scrapper.exceptions;

import java.io.Serial;

public class LinkNotExistsOrInaccessibleException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = 1L;

    public LinkNotExistsOrInaccessibleException(String link) {
        super("Ссылка не существует или недоступна: " + link);
    }
}
