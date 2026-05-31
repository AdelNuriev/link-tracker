package backend.academy.linktracker.scrapper.service;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.scrapper.dto.service.ReturningLinkResponse;
import backend.academy.linktracker.scrapper.repository.BaseIntegrationTest;
import backend.academy.linktracker.scrapper.testcontainer.ValkeyTestContainerConfiguration;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

@Transactional
@Import(ValkeyTestContainerConfiguration.class)
@DisplayName("Тесты кэширования ссылок")
class LinksCacheServiceTest extends BaseIntegrationTest {

    @Autowired
    private LinksCacheService linksCacheService;

    private Long testChatId;
    private List<ReturningLinkResponse> testLinks;

    @BeforeEach
    void setUp() {
        testChatId = 12345L;
        testLinks = List.of(
                new ReturningLinkResponse(1L, "https://github.com/user/repo", List.of("test", "important")),
                new ReturningLinkResponse(2L, "https://stackoverflow.com/questions/12345", List.of("question")));
    }

    @Test
    @DisplayName("Сохранение и получение из кэша")
    void testPutAndGet() {
        linksCacheService.put(testChatId, testLinks);
        var actual = linksCacheService.get(testChatId);

        assertThat(actual).isPresent();
        assertThat(actual.get()).hasSize(2);
        assertThat(actual.get().getFirst().url()).isEqualTo("https://github.com/user/repo");
    }

    @Test
    @DisplayName("Инвалидация кэша")
    void testEvict() {
        linksCacheService.put(testChatId, testLinks);
        linksCacheService.evict(testChatId);

        var actual = linksCacheService.get(testChatId);

        assertThat(actual).isEmpty();
    }

    @Test
    @DisplayName("Получение несуществующего ключа возвращает пустой Optional")
    void testGetNonExisting() {
        var actual = linksCacheService.get(99999L);
        assertThat(actual).isEmpty();
    }

    @Test
    @DisplayName("Перезапись существующего ключа")
    void testOverwrite() {
        List<ReturningLinkResponse> firstLinks =
                List.of(new ReturningLinkResponse(1L, "https://github.com/user/first", List.of()));
        List<ReturningLinkResponse> secondLinks =
                List.of(new ReturningLinkResponse(2L, "https://github.com/user/second", List.of("updated")));

        linksCacheService.put(testChatId, firstLinks);
        linksCacheService.put(testChatId, secondLinks);

        var actual = linksCacheService.get(testChatId);

        assertThat(actual).isPresent();
        assertThat(actual.get()).hasSize(1);
        assertThat(actual.get().getFirst().url()).isEqualTo("https://github.com/user/second");
    }
}
