package backend.academy.linktracker.scrapper.exceptions.bot;

import java.io.Serial;

public class UpdateSendingToBotException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = 1L;

    public UpdateSendingToBotException(Throwable cause) {
        super("Не получилось отправить сообщение боту", cause);
    }
}
