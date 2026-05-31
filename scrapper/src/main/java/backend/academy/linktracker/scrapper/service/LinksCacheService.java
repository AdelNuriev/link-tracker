package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.dto.service.ReturningLinkResponse;
import backend.academy.linktracker.scrapper.properties.ValkeyProperties;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class LinksCacheService {

    private static final String CACHE_KEY_PREFIX = "links:chat:";

    private final RedisTemplate<String, Object> redisTemplate;
    private final ValkeyProperties valkeyProperties;

    @SuppressWarnings("unchecked")
    public void put(Long chatId, List<ReturningLinkResponse> response) {
        String key = buildKey(chatId);
        try {
            Duration ttl = valkeyProperties.getCache().getTtl();
            redisTemplate.opsForValue().set(key, response, ttl.getSeconds(), TimeUnit.SECONDS);
            log.atDebug()
                    .setMessage("Ответ сохранен в кэш")
                    .addKeyValue("chatId", chatId)
                    .addKeyValue("ttlSeconds", ttl.getSeconds())
                    .addKeyValue("linksCount", response.size())
                    .log();
        } catch (Exception e) {
            log.atError()
                    .setMessage("Ошибка сохранения ответа в кэш")
                    .addKeyValue("chatId", chatId)
                    .setCause(e)
                    .log();
        }
    }

    @SuppressWarnings("unchecked")
    public Optional<List<ReturningLinkResponse>> get(Long chatId) {
        String key = buildKey(chatId);
        try {
            Object value = redisTemplate.opsForValue().get(key);
            if (value != null) {
                List<ReturningLinkResponse> result = (List<ReturningLinkResponse>) value;
                log.atDebug()
                        .setMessage("Кэш попадание")
                        .addKeyValue("chatId", chatId)
                        .addKeyValue("linksCount", result.size())
                        .log();
                return Optional.of(result);
            }
        } catch (Exception e) {
            log.atError()
                    .setMessage("Ошибка получения данных из кэша")
                    .addKeyValue("chatId", chatId)
                    .setCause(e)
                    .log();
            evict(chatId);
        }
        log.atDebug().setMessage("Кэш промах").addKeyValue("chatId", chatId).log();
        return Optional.empty();
    }

    public void evict(Long chatId) {
        String key = buildKey(chatId);
        redisTemplate.delete(key);
        log.atDebug()
                .setMessage("Кэш инвалидирован")
                .addKeyValue("chatId", chatId)
                .log();
    }

    private String buildKey(Long chatId) {
        return CACHE_KEY_PREFIX + chatId;
    }
}
