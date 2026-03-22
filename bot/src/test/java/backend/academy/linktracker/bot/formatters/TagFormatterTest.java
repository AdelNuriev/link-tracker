package backend.academy.linktracker.bot.formatters;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Тесты форматтера тегов")
class TagFormatterTest {

    private final TagFormatter tagFormatter = new TagFormatter();

    @Test
    @DisplayName("Форматирование null тегов должно вернуть 'без тегов'")
    void testFormatNullTags() {
        String result = tagFormatter.format(null);
        assertThat(result).isEqualTo("без тегов");
    }

    @Test
    @DisplayName("Форматирование пустого списка тегов должно вернуть 'без тегов'")
    void testFormatEmptyTags() {
        String result = tagFormatter.format(List.of());
        assertThat(result).isEqualTo("без тегов");
    }

    @Test
    @DisplayName("Форматирование списка тегов")
    void testFormatTags() {
        List<String> tags = List.of("work", "important", "urgent");
        String result = tagFormatter.format(tags);
        assertThat(result).isEqualTo("теги: work, important, urgent");
    }

    @Test
    @DisplayName("Парсинг null строки должен вернуть пустой список")
    void testParseNull() {
        List<String> result = tagFormatter.parse(null);
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("Парсинг пустой строки должен вернуть пустой список")
    void testParseEmpty() {
        List<String> result = tagFormatter.parse("");
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("Парсинг строки с тегами через запятую")
    void testParseTags() {
        String input = "work, important, urgent";
        List<String> result = tagFormatter.parse(input);
        assertThat(result)
            .hasSize(3)
            .containsExactly("work", "important", "urgent");
    }

    @Test
    @DisplayName("Парсинг строки с пробелами вокруг тегов")
    void testParseTagsWithSpaces() {
        String input = " work , important , urgent ";
        List<String> result = tagFormatter.parse(input);
        assertThat(result)
            .hasSize(3)
            .containsExactly("work", "important", "urgent");
    }

    @Test
    @DisplayName("Парсинг строки с пустыми тегами должен их игнорировать")
    void testParseWithEmptyTags() {
        String input = "work, , important, , urgent";
        List<String> result = tagFormatter.parse(input);
        assertThat(result)
            .hasSize(3)
            .containsExactly("work", "important", "urgent");
    }

    @Test
    @DisplayName("Парсинг тегов должен приводить их к нижнему регистру")
    void testParseToLowerCase() {
        String input = "WORK, Important, UrGeNt";
        List<String> result = tagFormatter.parse(input);
        assertThat(result)
            .containsExactly("work", "important", "urgent");
    }
}
