package backend.academy.linktracker.bot.formatters;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Тесты форматтера URL")
class UrlFormatterTest {

    private final UrlFormatter urlFormatter = new UrlFormatter();

    @ParameterizedTest(name = "Нормализация URL: {0} -> {1}")
    @CsvSource({
        "github.com/user/repo, https://github.com/user/repo",
        "https://github.com/user/repo, https://github.com/user/repo",
        "http://github.com/user/repo, http://github.com/user/repo",
        "stackoverflow.com/questions/123, https://stackoverflow.com/questions/123"
    })
    @DisplayName("Нормализация URL должна добавлять https:// если отсутствует")
    void testNormalize(String input, String expected) {
        String result = urlFormatter.normalize(input);
        assertThat(result).isEqualTo(expected);
    }

    @Test
    @DisplayName("Нормализация null должна вернуть null")
    void testNormalizeNull() {
        String result = urlFormatter.normalize(null);
        assertThat(result).isNull();
    }

    @Test
    @DisplayName("Форматирование валидного URL должно удалять query параметры")
    void testFormatValidUrl() {
        String url = "https://github.com/user/repo?tab=stars&ref=header";
        String result = urlFormatter.format(url);
        assertThat(result).isEqualTo("https://github.com/user/repo");
    }

    @Test
    @DisplayName("Форматирование URL с портом должно сохранять порт")
    void testFormatUrlWithPort() {
        String url = "https://github.com:8080/user/repo";
        String result = urlFormatter.format(url);
        assertThat(result).isEqualTo("https://github.com:8080/user/repo");
    }

    @Test
    @DisplayName("Форматирование URL с портом и query параметрами")
    void testFormatUrlWithPortAndQuery() {
        String url = "https://github.com:8080/user/repo?tab=stars";
        String result = urlFormatter.format(url);
        assertThat(result).isEqualTo("https://github.com:8080/user/repo");
    }

    @Test
    @DisplayName("Форматирование URL с портом и фрагментом")
    void testFormatUrlWithPortAndFragment() {
        String url = "https://github.com:8080/user/repo#section";
        String result = urlFormatter.format(url);
        assertThat(result).isEqualTo("https://github.com:8080/user/repo");
    }

    @Test
    @DisplayName("Форматирование невалидного URL должно вернуть исходный")
    void testFormatInvalidUrl() {
        String url = "not-a-valid-url";
        String result = urlFormatter.format(url);
        assertThat(result).isEqualTo(url);
    }
}
