package backend.academy.linktracker.scrapper.client;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import backend.academy.linktracker.scrapper.dto.LinkUpdate;
import backend.academy.linktracker.scrapper.properties.ResilienceProperties;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.RetryConfig;
import io.github.resilience4j.retry.RetryRegistry;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

@ExtendWith(MockitoExtension.class)
@DisplayName("Тесты Circuit Breaker и Fallback")
class ResilienceBotClientTest {

    @Mock
    private BotClient botClient;

    @Mock
    private KafkaTemplate<Long, Object> kafkaTemplate;

    private ResilienceBotClient resilienceBotClient;

    @BeforeEach
    void setUp() {
        ResilienceProperties properties = new ResilienceProperties();
        properties.getTimeout().setDuration(Duration.ofMillis(100));
        properties.getRetry().setMaxAttempts(2);
        properties.getRetry().setBackoffDelay(Duration.ofMillis(10));
        properties.getCircuitBreaker().setFailureRateThreshold(50.0);
        properties.getCircuitBreaker().setSlidingWindowSize(4);
        properties.getCircuitBreaker().setMinimumNumberOfCalls(2);
        properties.getCircuitBreaker().setWaitDurationInOpenState(Duration.ofMillis(500));

        CircuitBreakerConfig cbConfig = CircuitBreakerConfig.custom()
                .failureRateThreshold(50f)
                .slidingWindowSize(4)
                .minimumNumberOfCalls(2)
                .waitDurationInOpenState(Duration.ofMillis(500))
                .build();

        RetryConfig retryConfig = RetryConfig.custom()
                .maxAttempts(2)
                .waitDuration(Duration.ofMillis(10))
                .build();

        CircuitBreakerRegistry cbRegistry = CircuitBreakerRegistry.of(cbConfig);
        RetryRegistry retryRegistry = RetryRegistry.of(retryConfig);

        resilienceBotClient = new ResilienceBotClient(botClient, kafkaTemplate, cbRegistry, retryRegistry, properties);
    }

    @Test
    @DisplayName("При недоступности HTTP должен сработать fallback через Kafka")
    void testFallbackToKafkaWhenHttpFails() {
        LinkUpdate update = LinkUpdate.builder()
                .id(1L)
                .url("https://github.com/test/repo")
                .chatId(12345L)
                .description("Test update")
                .build();

        doThrow(new RuntimeException("HTTP service unavailable"))
                .when(botClient)
                .sendUpdate(any(LinkUpdate.class));

        resilienceBotClient.sendUpdate(update);

        verify(kafkaTemplate, atLeastOnce()).send(anyString(), anyLong(), any(LinkUpdate.class));
    }
}
