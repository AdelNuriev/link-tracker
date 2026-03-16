package backend.academy.linktracker.scrapper.exceptions;

public class LinkNotExistsOrInaccessibleException extends RuntimeException {
    public LinkNotExistsOrInaccessibleException(String link) {
        super("Ссылка не существует или недоступна: " + link);
    }
}
