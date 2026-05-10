package backend.academy.linktracker.bot.controller;

import backend.academy.linktracker.bot.service.TelegramBotCommandDispatcher;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.UpdatesListener;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class TelegramBotController implements UpdatesListener {

    private final TelegramBot telegramBot;
    private final TelegramBotCommandDispatcher commandDispatcher;

    @Override
    public int process(List<Update> updates) {
        for (Update update : updates) {
            if (update.message() != null && update.message().text() != null) {
                handleMessage(update);
            }
        }
        return CONFIRMED_UPDATES_ALL;
    }

    private void handleMessage(Update update) {
        try {
            Long chatId = update.message().chat().id();
            String messageText = update.message().text();
            String username = update.message().chat().username();

            log.atDebug()
                    .setMessage("Получено сообщение от пользователя")
                    .addKeyValue("username", "@" + username)
                    .addKeyValue("messageText", messageText)
                    .log();

            String response = commandDispatcher.dispatch(chatId, messageText);
            telegramBot.execute(new SendMessage(chatId, response));
        } catch (Exception e) {
            log.atError()
                    .setMessage("Ошибка при обработке сообщения")
                    .addKeyValue("errorMessage", e.getMessage())
                    .setCause(e)
                    .log();
        }
    }
}
