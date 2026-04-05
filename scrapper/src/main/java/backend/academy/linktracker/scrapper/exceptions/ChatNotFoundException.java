package backend.academy.linktracker.scrapper.exceptions;

import java.io.Serial;

public class ChatNotFoundException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = 1L;

    public ChatNotFoundException(String chatId) {
        super("Не найден чат с номером" + chatId);
    }
}
