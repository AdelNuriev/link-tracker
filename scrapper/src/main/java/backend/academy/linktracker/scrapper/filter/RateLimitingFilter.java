package backend.academy.linktracker.scrapper.filter;

import io.github.resilience4j.ratelimiter.RateLimiter;
import io.github.resilience4j.ratelimiter.RateLimiterRegistry;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Slf4j
@Component
@RequiredArgsConstructor
public class RateLimitingFilter extends OncePerRequestFilter {

    private final RateLimiterRegistry rateLimiterRegistry;
    private final ConcurrentHashMap<String, RateLimiter> rateLimiters = new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String clientIp = extractClientIp(request);
        String rateLimiterKey = "ip:" + clientIp;

        RateLimiter rateLimiter =
                rateLimiters.computeIfAbsent(rateLimiterKey, key -> rateLimiterRegistry.rateLimiter(key));

        if (rateLimiter.acquirePermission()) {
            log.atDebug()
                    .setMessage("Запрос разрешен Rate Limiter")
                    .addKeyValue("clientIp", clientIp)
                    .addKeyValue("uri", request.getRequestURI())
                    .log();
            filterChain.doFilter(request, response);
        } else {
            log.atWarn()
                    .setMessage("Превышен лимит запросов")
                    .addKeyValue("clientIp", clientIp)
                    .addKeyValue("uri", request.getRequestURI())
                    .log();
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.getWriter().write("Too many requests. Please try again later.");
        }
    }

    private String extractClientIp(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
