package backend.academy.linktracker.scrapper.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import jakarta.annotation.PostConstruct;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class MetricsService {

    private final MeterRegistry meterRegistry;
    private final Map<String, AtomicLong> linksOnTrackGauges = new ConcurrentHashMap<>();
    private final Map<String, Timer> requestDurationTimers = new ConcurrentHashMap<>();

    @PostConstruct
    public void init() {
        log.atInfo().setMessage("MetricsService инициализирован").log();
    }

    public void updateLinksOnTrack(String trackedSource, long count) {
        AtomicLong gauge = linksOnTrackGauges.computeIfAbsent(trackedSource, key -> {
            AtomicLong value = new AtomicLong(0);
            Gauge.builder("links_on_track_total", value, AtomicLong::doubleValue)
                    .tag("tracked_source", key)
                    .description("Количество ссылок в БД, поставленных на мониторинг")
                    .register(meterRegistry);
            return value;
        });
        gauge.set(count);
    }

    public Timer.Sample startRequestDuration(String scope, String scopeType) {
        String key = scope + ":" + scopeType;
        Timer timer = requestDurationTimers.computeIfAbsent(key, k -> Timer.builder("request_duration_ms_total")
                .tag("scope", scope)
                .tag("scope_type", scopeType)
                .description("Длительность одной операции в миллисекундах")
                .publishPercentileHistogram(true)
                .publishPercentiles(0.5, 0.95, 0.99)
                .register(meterRegistry));
        return Timer.start(meterRegistry);
    }

    public void stopRequestDuration(Timer.Sample sample, String scope, String scopeType) {
        String key = scope + ":" + scopeType;
        Timer timer = requestDurationTimers.get(key);
        if (timer != null) {
            sample.stop(timer);
        }
    }

    public void incrementApiRequests(String source) {
        Counter.builder("api_requests_total")
                .tag("source", source)
                .description("Счетчик пришедших к API запросов")
                .register(meterRegistry)
                .increment();
    }
}
