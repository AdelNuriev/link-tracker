package backend.academy.linktracker.scrapper.properties;

import java.time.Duration;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.resilience")
public class ResilienceProperties {
    private TimeoutConfig timeout = new TimeoutConfig();
    private RetryConfig retry = new RetryConfig();
    private CircuitBreakerConfig circuitBreaker = new CircuitBreakerConfig();
    private RateLimitingConfig rateLimiting = new RateLimitingConfig();

    @Getter
    @Setter
    public static class TimeoutConfig {
        private Duration duration;
    }

    @Getter
    @Setter
    public static class RetryConfig {
        private int maxAttempts;
        private Duration backoffDelay;
        private List<Integer> retryableStatuses;
    }

    @Getter
    @Setter
    public static class CircuitBreakerConfig {
        private String name = "scrapperCircuitBreaker";
        private double failureRateThreshold;
        private int slidingWindowSize;
        private int minimumNumberOfCalls;
        private Duration waitDurationInOpenState;
        private boolean automaticTransitionFromOpenToHalfOpenEnabled;
        private int permittedNumberOfCallsInHalfOpenState;
    }

    @Getter
    @Setter
    public static class RateLimitingConfig {
        private int limitForPeriod;
        private Duration limitRefreshPeriod;
        private Duration timeoutDuration;
    }
}
