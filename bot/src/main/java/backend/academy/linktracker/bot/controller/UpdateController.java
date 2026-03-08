package backend.academy.linktracker.bot.controller;

import backend.academy.linktracker.bot.dto.LinkUpdate;
import backend.academy.linktracker.bot.service.LinkService;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.request.SendMessage;
import java.util.List;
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
    private final LinkService linkService;

    @PostMapping("/updates")
    public ResponseEntity<Void> sendUpdates(@RequestBody LinkUpdate update) {
        log.info("Received update for link: {}", update.url());

        List<Long> subscribers = linkService.getSubscribersForLink(update.url());

        if (subscribers.isEmpty()) {
            log.debug("No subscribers for link: {}", update.url());
            return ResponseEntity.ok().build();
        }

        String message = String.format("Обновление по ссылке %s\n%s", update.url(), update.description());

        int sent = 0;
        for (Long chatId : subscribers) {
            try {
                telegramBot.execute(new SendMessage(chatId, message));
                sent++;
                log.debug("Update sent to chat: {}", chatId);
            } catch (Exception e) {
                log.error("Failed to send update to chat: {}", chatId, e);
            }
        }

        log.info("Update sent to {}/{} subscribers", sent, subscribers.size());
        return ResponseEntity.ok().build();
    }
}
