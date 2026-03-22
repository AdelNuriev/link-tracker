package backend.academy.linktracker.bot.validation.validator;

import backend.academy.linktracker.bot.validation.ValidTag;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Тесты валидатора тегов")
class TagValidatorTest {

    @Mock
    private ValidTag annotation;

    private TagValidator validator;

    @BeforeEach
    void setUp() {
        when(annotation.maxTags()).thenReturn(10);
        when(annotation.maxTagLength()).thenReturn(30);
        validator = new TagValidator();
        validator.initialize(annotation);
    }

    @Test
    @DisplayName("Null теги считаются валидными")
    void testNullTags() {
        boolean result = validator.isValid(null, null);
        assertThat(result).isTrue();
    }

    @Test
    @DisplayName("Пустой список тегов считается валидным")
    void testEmptyTags() {
        boolean result = validator.isValid(List.of(), null);
        assertThat(result).isTrue();
    }

    @Test
    @DisplayName("Валидные теги")
    void testValidTags() {
        List<String> tags = List.of("work", "important", "urgent123", "tag-name", "tag_name");
        boolean result = validator.isValid(tags, null);
        assertThat(result).isTrue();
    }

    @Test
    @DisplayName("Теги с кириллицей считаются валидными")
    void testCyrillicTags() {
        List<String> tags = List.of("работа", "важное", "срочно");
        boolean result = validator.isValid(tags, null);
        assertThat(result).isTrue();
    }

    @Test
    @DisplayName("Превышение максимального количества тегов")
    void testTooManyTags() {
        when(annotation.maxTags()).thenReturn(2);
        validator.initialize(annotation);
        List<String> tags = List.of("tag1", "tag2", "tag3");
        boolean result = validator.isValid(tags, null);
        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("Превышение максимальной длины тега")
    void testTagTooLong() {
        when(annotation.maxTagLength()).thenReturn(5);
        validator.initialize(annotation);
        List<String> tags = List.of("toolongtag");
        boolean result = validator.isValid(tags, null);
        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("Тег с недопустимыми символами")
    void testInvalidCharacters() {
        List<String> tags = List.of("work!", "important@", "urgent#");
        boolean result = validator.isValid(tags, null);
        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("Пустой тег в списке")
    void testEmptyTag() {
        List<String> tags = List.of("work", "", "important");
        boolean result = validator.isValid(tags, null);
        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("Тег с пробелами внутри")
    void testTagWithSpaces() {
        List<String> tags = List.of("work item", "important");
        boolean result = validator.isValid(tags, null);
        assertThat(result).isFalse();
    }
}
