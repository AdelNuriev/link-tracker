package backend.academy.linktracker.bot.validation.validator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.bot.validation.ValidUrl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Тесты валидатора URL")
class UrlValidatorTest {

    @Mock
    private ValidUrl annotation;

    private UrlValidator validator;

    @BeforeEach
    void setUp() {
        when(annotation.allowLocalhost()).thenReturn(true);
        when(annotation.allowIp()).thenReturn(true);
        validator = new UrlValidator();
        validator.initialize(annotation);
    }

    @ParameterizedTest(name = "Валидный URL: {0}")
    @ValueSource(
            strings = {
                "https://github.com/user/repo",
                "http://github.com/user/repo",
                "https://stackoverflow.com/questions/12345",
                "https://www.github.com/user/repo",
                "https://github.com/user/repo.git",
                "https://github.com:8080/user/repo"
            })
    @DisplayName("Валидные URL должны проходить проверку")
    void testValidUrls(String url) {
        boolean result = validator.isValid(url, null);
        assertThat(result).isTrue();
    }

    @ParameterizedTest(name = "Невалидный URL: {0}")
    @ValueSource(strings = {"not-a-url", "https://", "http://", "ftp://github.com/user/repo", "file:///etc/passwd"})
    @DisplayName("Невалидные URL не должны проходить проверку")
    void testInvalidUrls(String url) {
        boolean result = validator.isValid(url, null);
        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("Null URL не должен проходить проверку")
    void testNullUrl() {
        boolean result = validator.isValid(null, null);
        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("Пустой URL не должен проходить проверку")
    void testEmptyUrl() {
        boolean result = validator.isValid("", null);
        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("URL с пробелами не должен проходить проверку")
    void testUrlWithSpaces() {
        boolean result = validator.isValid("https://github.com/user/repo with spaces", null);
        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("Запрет localhost при allowLocalhost=false")
    void testLocalhostDisabled() {
        when(annotation.allowLocalhost()).thenReturn(false);
        validator.initialize(annotation);

        boolean result = validator.isValid("http://localhost:8080/api", null);

        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("Разрешение localhost при allowLocalhost=true")
    void testLocalhostEnabled() {
        when(annotation.allowLocalhost()).thenReturn(true);
        validator.initialize(annotation);

        boolean result = validator.isValid("http://localhost:8080/api", null);

        assertThat(result).isTrue();
    }

    @Test
    @DisplayName("Запрет IP адресов при allowIp=false")
    void testIpDisabled() {
        when(annotation.allowIp()).thenReturn(false);
        validator.initialize(annotation);

        boolean result = validator.isValid("http://192.168.1.1/api", null);

        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("Разрешение IP адресов при allowIp=true")
    void testIpEnabled() {
        when(annotation.allowIp()).thenReturn(true);
        validator.initialize(annotation);

        boolean result = validator.isValid("http://192.168.1.1/api", null);

        assertThat(result).isTrue();
    }

    @Test
    @DisplayName("URL с портом должен быть валидным")
    void testUrlWithPort() {
        boolean result = validator.isValid("https://github.com:8443/user/repo", null);
        assertThat(result).isTrue();
    }
}
