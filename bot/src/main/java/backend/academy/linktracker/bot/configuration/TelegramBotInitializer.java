package backend.academy.linktracker.bot.configuration;

import backend.academy.linktracker.bot.controller.TelegramBotController;
import backend.academy.linktracker.bot.utils.CommandTypesUtil;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.model.BotCommand;
import com.pengrad.telegrambot.request.SetMyCommands;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class TelegramBotInitializer {

    private final TelegramBot telegramBot;
    private final TelegramBotController botController;

    @PostConstruct
    public void init() {
        try {
            BotCommand[] commands = CommandTypesUtil.fromTypeToBotCommand();
            telegramBot.execute(new SetMyCommands(commands));
            telegramBot.setUpdatesListener(botController);
            log.atInfo()
                .setMessage("Бот успешно инициализирован")
                .log();
        } catch (Exception e) {
            log.atError()
                .setMessage("Ошибка при инициализации бота")
                .addKeyValue("errorMessage", e.getMessage())
                .setCause(e)
                .log();
        }
    }
}
