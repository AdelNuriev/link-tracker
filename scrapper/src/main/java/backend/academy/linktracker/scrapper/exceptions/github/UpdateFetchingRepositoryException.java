package backend.academy.linktracker.scrapper.exceptions.github;

import java.io.Serial;

public class UpdateFetchingRepositoryException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = 1L;

    public UpdateFetchingRepositoryException(Throwable cause) {
        super("Не удалось получить обновление репозитория", cause);
    }
}
