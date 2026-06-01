package backend.academy.linktracker.bot.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class BotMetricsService {

    private final MeterRegistry meterRegistry;
    private final Map<String, Counter> commandCounters = new ConcurrentHashMap<>();
    private final Map<String, Timer> commandDurationTimers = new ConcurrentHashMap<>();
    private Counter sentNotificationCounter;

    @PostConstruct
    public void init() {
        sentNotificationCounter = Counter.builder("sent_notification_total")
            .description("Счетчик отправленных нотификаций")
            .register(meterRegistry);
        log.atInfo().setMessage("BotMetricsService инициализирован").log();
    }

    public void incrementCommand(String command) {
        Counter counter = commandCounters.computeIfAbsent(command, cmd ->
            Counter.builder("command_requests_total")
                .tag("command", cmd)
                .description("Счетчик обработанных команд в боте")
                .register(meterRegistry)
        );
        counter.increment();
    }

    public Timer.Sample startCommandDuration(String scope, String scopeType) {
        String key = scope + ":" + scopeType;
        Timer timer = commandDurationTimers.computeIfAbsent(key, k ->
            Timer.builder("command_duration_ms_total")
                .tag("scope", scope)
                .tag("scope_type", scopeType)
                .description("Длительность одной операции в миллисекундах")
                .publishPercentileHistogram(true)
                .publishPercentiles(0.5, 0.95, 0.99)
                .register(meterRegistry)
        );
        return Timer.start(meterRegistry);
    }

    public void stopCommandDuration(Timer.Sample sample, String scope, String scopeType) {
        String key = scope + ":" + scopeType;
        Timer timer = commandDurationTimers.get(key);
        if (timer != null) {
            sample.stop(timer);
        }
    }

    public void incrementSentNotification() {
        sentNotificationCounter.increment();
    }
}
