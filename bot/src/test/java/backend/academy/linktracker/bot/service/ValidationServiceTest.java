package backend.academy.linktracker.bot.service;

import backend.academy.linktracker.bot.dto.TrackLinkRequest;
import backend.academy.linktracker.bot.model.ValidationResult;
import jakarta.validation.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Тесты сервиса валидации")
class ValidationServiceTest {

    private ValidationService validationService;

    @BeforeEach
    void setUp() {
        validationService = new ValidationService();
    }

    @Test
    @DisplayName("Валидация валидного объекта не должна выбрасывать исключение")
    void testValidateValidObject() {
        TrackLinkRequest request = new TrackLinkRequest(12345L, "https://github.com/user/repo", List.of("work"));

        validationService.validateAndThrow(request);
    }

    @Test
    @DisplayName("Валидация невалидного объекта должна выбрасывать ValidationException")
    void testValidateInvalidObject() {
        TrackLinkRequest request = new TrackLinkRequest(-1L, "", List.of("!@#"));

        assertThatThrownBy(() -> validationService.validateAndThrow(request))
            .isInstanceOf(ValidationException.class);
    }

    @Test
    @DisplayName("validateWithDetails для валидного объекта возвращает valid результат")
    void testValidateWithDetailsValid() {
        TrackLinkRequest request = new TrackLinkRequest(12345L, "https://github.com/user/repo", List.of("work"));

        ValidationResult result = validationService.validateWithDetails(request);

        assertThat(result.isValid()).isTrue();
        assertThat(result.isInvalid()).isFalse();
    }

    @Test
    @DisplayName("validateWithDetails для невалидного объекта возвращает invalid результат с сообщением")
    void testValidateWithDetailsInvalid() {
        TrackLinkRequest request = new TrackLinkRequest(-1L, "", List.of("!@#"));

        ValidationResult result = validationService.validateWithDetails(request);

        assertThat(result.isValid()).isFalse();
        assertThat(result.isInvalid()).isTrue();
        assertThat(result.getMessage()).isNotNull();
        assertThat(result.getDetailedMessage()).isNotNull();
    }
}
