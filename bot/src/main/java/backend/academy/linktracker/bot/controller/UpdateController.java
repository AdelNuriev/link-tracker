package backend.academy.linktracker.bot.controller;

import backend.academy.linktracker.bot.dto.LinkUpdate;
import backend.academy.linktracker.bot.model.ValidationResult;
import backend.academy.linktracker.bot.service.ValidationService;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.request.SendMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class UpdateController {

    private final TelegramBot telegramBot;
    private final ValidationService validationService;

    @PostMapping("/updates")
    public ResponseEntity<?> sendUpdates(@RequestBody LinkUpdate update) {
        log.atInfo()
                .setMessage("Получено обновление по ссылке")
                .addKeyValue("url", update.url())
                .log();

        ValidationResult validationResult = validationService.validateWithDetails(update);

        if (validationResult.isInvalid()) {
            return ResponseEntity.badRequest().body(validationResult.getDetailedMessage());
        }

        try {
            String message =
                    String.format("Обнаружены обновления по ссылке %s%n%s", update.url(), update.description());
            telegramBot.execute(new SendMessage(Long.parseLong(update.chatId()), message));
            log.atInfo()
                    .setMessage("Обновление отправлено в чат")
                    .addKeyValue("chatId", update.chatId())
                    .log();
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            log.atError()
                    .setMessage("Ошибка при отправке обновления в чат")
                    .addKeyValue("chatId", update.chatId())
                    .setCause(e)
                    .log();
            return ResponseEntity.internalServerError().body("Не удалось отправить обновление в Telegram");
        }
    }
}
