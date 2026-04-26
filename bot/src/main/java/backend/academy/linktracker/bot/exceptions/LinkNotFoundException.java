package backend.academy.linktracker.bot.exceptions;

import java.io.Serial;

public class LinkNotFoundException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = 1L;

    public LinkNotFoundException(String link) {
        super("Ссылка не найдена: " + link);
    }
}
