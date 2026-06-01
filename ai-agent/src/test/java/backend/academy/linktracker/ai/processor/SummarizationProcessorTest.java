package backend.academy.linktracker.ai.processor;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.ai.client.HuggingFaceClient;
import backend.academy.linktracker.ai.properties.AiAgentProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Тесты суммаризации обновлений")
class SummarizationProcessorTest {

    @Mock
    private HuggingFaceClient huggingFaceClient;

    private SummarizationProcessor summarizationProcessor;

    @BeforeEach
    void setUp() {
        AiAgentProperties properties = new AiAgentProperties();
        properties.getSummarization().setThreshold(50);
        properties.getSummarization().setAiProvider(AiAgentProperties.AiProvider.MOCK);
        summarizationProcessor = new SummarizationProcessor(properties, huggingFaceClient);
    }

    @Test
    @DisplayName("TC-3.2: Короткий текст не суммаризируется")
    void testShortTextNoSummarization() {
        String shortText = "This is a short text.";

        String result = summarizationProcessor.summarize(shortText);

        assertThat(result).isEqualTo(shortText);
    }

    @Test
    @DisplayName("TC-3.1: Длинный текст суммаризируется через заглушку")
    void testLongTextSummarizedWithMock() {
        String longText = "A".repeat(100);

        String result = summarizationProcessor.summarize(longText);

        assertThat(result).hasSize(50 + 3);
        assertThat(result).endsWith("...");
    }
}
