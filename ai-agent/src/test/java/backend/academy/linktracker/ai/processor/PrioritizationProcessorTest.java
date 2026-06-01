package backend.academy.linktracker.ai.processor;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.ai.properties.AiAgentProperties;
import backend.academy.linktracker.ai.properties.AiAgentProperties.Priority;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Тесты приоритизации обновлений")
class PrioritizationProcessorTest {

    private PrioritizationProcessor processor;
    private AiAgentProperties properties;

    @BeforeEach
    void setUp() {
        properties = new AiAgentProperties();
        properties.getPrioritization().setHighKeywords(List.of("critical", "urgent", "breaking", "security"));
        properties.getPrioritization().setLowKeywords(List.of("minor", "typo", "chore", "docs"));
        processor = new PrioritizationProcessor(properties);
    }

    @Test
    @DisplayName("TC-1.1: Обновление высокой значимости - HIGH")
    void testHighPriority() {
        String text = "This is a critical security vulnerability that needs immediate attention";

        Priority result = processor.determinePriority(text);

        assertThat(result).isEqualTo(Priority.HIGH);
    }

    @Test
    @DisplayName("TC-1.2: Обновление обычной значимости - MEDIUM")
    void testMediumPriority() {
        String text = "This is a regular update without any special keywords";

        Priority result = processor.determinePriority(text);

        assertThat(result).isEqualTo(Priority.MEDIUM);
    }

    @Test
    @DisplayName("TC-1.3: Обновление низкой значимости - LOW")
    void testLowPriority() {
        String text = "This is a minor typo fix in the documentation";

        Priority result = processor.determinePriority(text);

        assertThat(result).isEqualTo(Priority.LOW);
    }

    @Test
    @DisplayName("HIGH приоритет важнее LOW (содержит оба типа ключевых слов)")
    void testHighOverridesLow() {
        String text = "critical issue with minor typo";

        Priority result = processor.determinePriority(text);

        assertThat(result).isEqualTo(Priority.HIGH);
    }
}
