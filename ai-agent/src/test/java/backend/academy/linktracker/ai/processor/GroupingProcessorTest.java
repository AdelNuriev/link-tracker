package backend.academy.linktracker.ai.processor;

import backend.academy.linktracker.ai.model.GroupedUpdate;
import backend.academy.linktracker.ai.model.ProcessedLinkUpdate;
import backend.academy.linktracker.ai.model.RawLinkUpdate;
import backend.academy.linktracker.ai.properties.AiAgentProperties;
import backend.academy.linktracker.ai.properties.AiAgentProperties.Priority;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Тесты группировки обновлений")
class GroupingProcessorTest {

    private GroupingProcessor groupingProcessor;
    private AiAgentProperties properties;

    @BeforeEach
    void setUp() {
        properties = new AiAgentProperties();
        properties.getGrouping().setWindowMs(30000);
        groupingProcessor = new GroupingProcessor(properties);
    }

    @Test
    @DisplayName("TC-2.1: Группировка нескольких обновлений для одного chatId")
    void testGroupMultipleUpdates() {
        Long chatId = 123L;
        RawLinkUpdate update1 = RawLinkUpdate.builder()
                .id(1L)
                .description("First update")
                .tgChatIds(List.of(chatId))
                .eventType("GITHUB")
                .build();
        RawLinkUpdate update2 = RawLinkUpdate.builder()
                .id(2L)
                .description("Second update")
                .tgChatIds(List.of(chatId))
                .eventType("GITHUB")
                .build();

        groupingProcessor.addUpdate(update1, Priority.MEDIUM);
        groupingProcessor.addUpdate(update2, Priority.HIGH);

        List<ProcessedLinkUpdate> result = groupingProcessor.flushExpiredGroups();

        assertThat(result).hasSize(1);
        String description = result.getFirst().getDescription();
        assertThat(description).contains("1. First update");
        assertThat(description).contains("2. Second update");
        assertThat(result.getFirst().getPriority()).isEqualTo("HIGH");
    }

    @Test
    @DisplayName("TC-2.2: Одиночное обновление - группировка не применяется")
    void testSingleUpdateNoGrouping() throws InterruptedException {
        Long chatId = 123L;
        RawLinkUpdate update = RawLinkUpdate.builder()
                .id(1L)
                .description("Single update")
                .tgChatIds(List.of(chatId))
                .eventType("GITHUB")
                .build();

        groupingProcessor.addUpdate(update, Priority.MEDIUM);

        List<ProcessedLinkUpdate> result = groupingProcessor.flushAll();

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getDescription()).isEqualTo("Single update");
    }

    @Test
    @DisplayName("Разные chatId не группируются вместе")
    void testDifferentChatIdsNotGrouped() {
        RawLinkUpdate update1 = RawLinkUpdate.builder()
                .id(1L)
                .description("Update for chat 1")
                .tgChatIds(List.of(111L))
                .eventType("GITHUB")
                .build();
        RawLinkUpdate update2 = RawLinkUpdate.builder()
                .id(2L)
                .description("Update for chat 2")
                .tgChatIds(List.of(222L))
                .eventType("GITHUB")
                .build();

        groupingProcessor.addUpdate(update1, Priority.MEDIUM);
        groupingProcessor.addUpdate(update2, Priority.HIGH);

        List<ProcessedLinkUpdate> result = groupingProcessor.flushAll();

        assertThat(result).hasSize(2);
    }

    @Test
    @DisplayName("Один chatId с несколькими обновлениями - приоритет максимальный")
    void testMaxPriorityAmongGrouped() {
        Long chatId = 123L;
        RawLinkUpdate update1 = RawLinkUpdate.builder()
                .id(1L)
                .description("Low priority update")
                .tgChatIds(List.of(chatId))
                .build();
        RawLinkUpdate update2 = RawLinkUpdate.builder()
                .id(2L)
                .description("High priority update")
                .tgChatIds(List.of(chatId))
                .build();

        groupingProcessor.addUpdate(update1, Priority.LOW);
        groupingProcessor.addUpdate(update2, Priority.HIGH);

        List<ProcessedLinkUpdate> result = groupingProcessor.flushAll();

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getPriority()).isEqualTo("HIGH");
    }
}
