package backend.academy.linktracker.scrapper.exceptions.stackoverflow;

import java.io.Serial;

public class UpdateFetchingQuestionException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = 1L;

    public UpdateFetchingQuestionException(Throwable cause) {
        super("Не удалось получить обновление вопроса", cause);
    }
}
