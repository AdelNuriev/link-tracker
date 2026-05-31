package backend.academy.linktracker.scrapper.configuration;

import backend.academy.linktracker.scrapper.properties.ResilienceProperties;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.ratelimiter.RateLimiterConfig;
import io.github.resilience4j.ratelimiter.RateLimiterRegistry;
import io.github.resilience4j.retry.RetryConfig;
import io.github.resilience4j.retry.RetryRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class ResilienceConfiguration {

    private final ResilienceProperties resilienceProperties;

    @Bean
    public CircuitBreakerRegistry circuitBreakerRegistry() {
        CircuitBreakerConfig config = CircuitBreakerConfig.custom()
                .failureRateThreshold(
                        (float) resilienceProperties.getCircuitBreaker().getFailureRateThreshold())
                .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(resilienceProperties.getCircuitBreaker().getSlidingWindowSize())
                .minimumNumberOfCalls(resilienceProperties.getCircuitBreaker().getMinimumNumberOfCalls())
                .waitDurationInOpenState(
                        resilienceProperties.getCircuitBreaker().getWaitDurationInOpenState())
                .automaticTransitionFromOpenToHalfOpenEnabled(
                        resilienceProperties.getCircuitBreaker().isAutomaticTransitionFromOpenToHalfOpenEnabled())
                .permittedNumberOfCallsInHalfOpenState(
                        resilienceProperties.getCircuitBreaker().getPermittedNumberOfCallsInHalfOpenState())
                .build();

        log.atInfo()
                .setMessage("Circuit Breaker настроен")
                .addKeyValue(
                        "failureRateThreshold",
                        resilienceProperties.getCircuitBreaker().getFailureRateThreshold())
                .addKeyValue(
                        "slidingWindowSize",
                        resilienceProperties.getCircuitBreaker().getSlidingWindowSize())
                .log();

        return CircuitBreakerRegistry.of(config);
    }

    @Bean
    public RetryRegistry retryRegistry() {
        RetryConfig config = RetryConfig.custom()
                .maxAttempts(resilienceProperties.getRetry().getMaxAttempts())
                .waitDuration(resilienceProperties.getRetry().getBackoffDelay())
                .retryOnResult(response -> {
                    if (response instanceof org.springframework.http.ResponseEntity<?> entity) {
                        int statusCode = entity.getStatusCode().value();
                        return resilienceProperties
                                .getRetry()
                                .getRetryableStatuses()
                                .contains(statusCode);
                    }
                    return false;
                })
                .build();

        log.atInfo()
                .setMessage("Retry настроен")
                .addKeyValue("maxAttempts", resilienceProperties.getRetry().getMaxAttempts())
                .addKeyValue(
                        "backoffDelay",
                        resilienceProperties.getRetry().getBackoffDelay().toMillis())
                .addKeyValue(
                        "retryableStatuses", resilienceProperties.getRetry().getRetryableStatuses())
                .log();

        return RetryRegistry.of(config);
    }

    @Bean
    public RateLimiterRegistry rateLimiterRegistry() {
        RateLimiterConfig config = RateLimiterConfig.custom()
                .limitForPeriod(resilienceProperties.getRateLimiting().getLimitForPeriod())
                .limitRefreshPeriod(resilienceProperties.getRateLimiting().getLimitRefreshPeriod())
                .timeoutDuration(resilienceProperties.getRateLimiting().getTimeoutDuration())
                .build();

        log.atInfo()
                .setMessage("Rate Limiter настроен")
                .addKeyValue(
                        "limitForPeriod", resilienceProperties.getRateLimiting().getLimitForPeriod())
                .addKeyValue(
                        "limitRefreshPeriod",
                        resilienceProperties
                                .getRateLimiting()
                                .getLimitRefreshPeriod()
                                .toMillis())
                .log();

        return RateLimiterRegistry.of(config);
    }
}
