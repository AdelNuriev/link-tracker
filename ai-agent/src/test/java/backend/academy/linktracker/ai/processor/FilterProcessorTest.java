package backend.academy.linktracker.ai.processor;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.ai.model.RawLinkUpdate;
import backend.academy.linktracker.ai.properties.AiAgentProperties;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Тесты фильтрации обновлений")
class FilterProcessorTest {

    private FilterProcessor filterProcessor;

    @BeforeEach
    void setUp() {
        AiAgentProperties properties = new AiAgentProperties();
        properties.getFiltering().setStopWords(List.of("spam", "ads", "promo"));
        properties.getFiltering().setExcludedAuthors(List.of("bot-user", "github-actions"));
        properties.getFiltering().setMinLength(20);
        filterProcessor = new FilterProcessor(properties);
    }

    @Test
    @DisplayName("TC-2.1: Фильтрация по стоп-словам")
    void testFilterByStopWords() {
        RawLinkUpdate update = RawLinkUpdate.builder()
                .id(1L)
                .description("This is a spam message")
                .author("real-user")
                .tgChatIds(List.of(123L))
                .build();

        boolean result = filterProcessor.shouldProcess(update);

        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("TC-2.2: Фильтрация по автору")
    void testFilterByExcludedAuthor() {
        RawLinkUpdate update = RawLinkUpdate.builder()
                .id(1L)
                .description("Valid update message")
                .author("bot-user")
                .tgChatIds(List.of(123L))
                .build();

        boolean result = filterProcessor.shouldProcess(update);

        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("TC-2.3: Фильтрация по минимальной длине")
    void testFilterByMinLength() {
        RawLinkUpdate update = RawLinkUpdate.builder()
                .id(1L)
                .description("Short")
                .author("real-user")
                .tgChatIds(List.of(123L))
                .build();

        boolean result = filterProcessor.shouldProcess(update);

        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("TC-2.4: Пропуск валидного обновления")
    void testPassValidUpdate() {
        RawLinkUpdate update = RawLinkUpdate.builder()
                .id(1L)
                .description("This is a valid update message that is long enough")
                .author("real-user")
                .tgChatIds(List.of(123L))
                .build();

        boolean result = filterProcessor.shouldProcess(update);

        assertThat(result).isTrue();
    }
}
