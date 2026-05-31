package backend.academy.linktracker.scrapper.client;

import backend.academy.linktracker.scrapper.dto.LinkUpdate;
import backend.academy.linktracker.scrapper.properties.ResilienceProperties;
import backend.academy.linktracker.scrapper.service.UpdateSender;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryRegistry;
import io.github.resilience4j.timelimiter.TimeLimiter;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeoutException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ResilienceBotClient implements UpdateSender {

    private final BotClient botClient;
    private final KafkaTemplate<Long, Object> kafkaTemplate;
    private final CircuitBreakerRegistry circuitBreakerRegistry;
    private final RetryRegistry retryRegistry;
    private final ResilienceProperties resilienceProperties;

    private static final String CIRCUIT_BREAKER_NAME = "botClientCircuitBreaker";
    private static final String RETRY_NAME = "botClientRetry";

    @Override
    public void sendUpdate(LinkUpdate linkUpdate) {
        CircuitBreaker circuitBreaker = circuitBreakerRegistry.circuitBreaker(CIRCUIT_BREAKER_NAME);
        Retry retry = retryRegistry.retry(RETRY_NAME);

        try {
            CircuitBreaker.decorateSupplier(circuitBreaker, () -> {
                        try {
                            return Retry.decorateSupplier(retry, () -> {
                                        try {
                                            return executeWithTimeout(linkUpdate);
                                        } catch (Exception e) {
                                            log.atWarn()
                                                    .setMessage("Ошибка при отправке через HTTP")
                                                    .addKeyValue("url", linkUpdate.url())
                                                    .addKeyValue("chatId", linkUpdate.chatId())
                                                    .setCause(e)
                                                    .log();
                                            throw new RuntimeException(e);
                                        }
                                    })
                                    .get();
                        } catch (Exception e) {
                            return null;
                        }
                    })
                    .get();

            log.atDebug()
                    .setMessage("Уведомление отправлено через HTTP")
                    .addKeyValue("url", linkUpdate.url())
                    .addKeyValue("chatId", linkUpdate.chatId())
                    .log();

        } catch (Exception e) {
            log.atWarn()
                    .setMessage("Circuit Breaker OPEN или ошибка HTTP, переключение на Kafka fallback")
                    .addKeyValue("url", linkUpdate.url())
                    .addKeyValue("chatId", linkUpdate.chatId())
                    .addKeyValue("circuitBreakerState", circuitBreaker.getState())
                    .log();

            sendViaKafka(linkUpdate);
        }
    }

    private Void executeWithTimeout(LinkUpdate linkUpdate) throws Exception {
        Duration timeoutDuration = resilienceProperties.getTimeout().getDuration();
        TimeLimiter timeLimiter = TimeLimiter.of(Duration.ofMillis(timeoutDuration.toMillis()));

        CompletableFuture<Void> future = CompletableFuture.supplyAsync(() -> {
            botClient.sendUpdate(linkUpdate);
            return null;
        });

        try {
            return timeLimiter.executeFutureSupplier(() -> future);
        } catch (TimeoutException e) {
            log.atError()
                    .setMessage("Timeout при отправке уведомления")
                    .addKeyValue("url", linkUpdate.url())
                    .addKeyValue("chatId", linkUpdate.chatId())
                    .addKeyValue("timeoutMs", timeoutDuration.toMillis())
                    .log();
            throw new TimeoutException("HTTP request timed out after " + timeoutDuration.toMillis() + "ms");
        }
    }

    private void sendViaKafka(LinkUpdate linkUpdate) {
        try {
            String topic = "link-updates-fallback";
            kafkaTemplate.send(topic, linkUpdate.chatId(), linkUpdate);
            log.atInfo()
                    .setMessage("Уведомление отправлено через Kafka (fallback)")
                    .addKeyValue("url", linkUpdate.url())
                    .addKeyValue("chatId", linkUpdate.chatId())
                    .log();
        } catch (Exception e) {
            log.atError()
                    .setMessage("Ошибка при отправке через Kafka fallback")
                    .addKeyValue("url", linkUpdate.url())
                    .addKeyValue("chatId", linkUpdate.chatId())
                    .setCause(e)
                    .log();
        }
    }
}
