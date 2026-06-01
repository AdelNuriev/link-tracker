package backend.academy.linktracker.bot.consumer;

import backend.academy.linktracker.bot.service.BotMetricsService;
import backend.academy.linktracker.kafka.model.generated.LinkUpdate;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.request.SendMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class LinkUpdateConsumer {

    private final TelegramBot telegramBot;
    private final BotMetricsService botMetricsService;

    @KafkaListener(
        topics = "${app.kafka.link-updates-topic}",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void consume(ConsumerRecord<Long, LinkUpdate> record, Acknowledgment acknowledgment) {
        LinkUpdate update = record.value();
        log.info("Получено обновление из Kafka: url={}, chatId={}, eventType={}",
            update.getUrl(), update.getChatId(), update.getEventType());
        try {
            String message = String.format(
                "🔔 Обновление по ссылке %s%n%n%s%n%n📅 Время: %s",
                update.getUrl(),
                update.getDescription(),
                update.getCreatedAt()
            );
            telegramBot.execute(new SendMessage(update.getChatId(), message));
            botMetricsService.incrementSentNotification();
            log.info("Уведомление отправлено в Telegram: chatId={}", update.getChatId());
            acknowledgment.acknowledge();
        } catch (Exception e) {
            log.error("Ошибка при отправке уведомления в Telegram: chatId={}", update.getChatId(), e);
        }
    }
}
