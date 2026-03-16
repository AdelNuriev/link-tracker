package backend.academy.linktracker.scrapper.exceptions;

public class UnsupportedLinkException extends RuntimeException {
    public UnsupportedLinkException(String link) {
        super("Неподдерживаемый формат ссылки:" + link);
    }
}
