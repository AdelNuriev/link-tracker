package backend.academy.linktracker.scrapper.exceptions;

import java.io.Serial;

public class UnsupportedLinkException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = 1L;

    public UnsupportedLinkException(String link) {
        super("Неподдерживаемый формат ссылки:" + link);
    }
}
