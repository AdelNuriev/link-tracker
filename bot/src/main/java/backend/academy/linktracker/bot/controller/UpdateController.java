package backend.academy.linktracker.bot.controller;

import backend.academy.linktracker.bot.dto.LinkUpdate;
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

    @PostMapping("/updates")
    public ResponseEntity<Void> sendUpdates(@RequestBody LinkUpdate update) {
        log.info("Received update for link: {}", update.url());

        try {
            String message = String.format("Обновление по ссылке %s\n\n%s", update.url(), update.description());
            telegramBot.execute(new SendMessage(Long.parseLong(update.chatId()), message));
            log.info("Update sent to chat: {}", update.chatId());
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            log.error("Failed to send update to chat: {}", update.chatId(), e);
            return ResponseEntity.internalServerError().build();
        }
    }
}
