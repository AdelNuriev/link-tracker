package backend.academy.linktracker.scrapper.exceptions;

public class ChatNotFoundException extends RuntimeException {
    public ChatNotFoundException(String chatId) {
        super("Не найден чат с номером" + chatId);
    }
}
