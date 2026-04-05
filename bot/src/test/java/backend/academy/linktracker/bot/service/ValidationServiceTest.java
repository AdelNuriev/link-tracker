package backend.academy.linktracker.bot.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.bot.dto.TrackLinkRequest;
import backend.academy.linktracker.bot.model.ValidationResult;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ValidationException;
import jakarta.validation.Validator;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Тесты сервиса валидации")
class ValidationServiceTest {

    @Mock
    private Validator validator;

    @InjectMocks
    private ValidationService validationService;

    @Test
    @DisplayName("Валидация валидного объекта не должна выбрасывать исключение")
    void testValidateValidObject() {
        TrackLinkRequest request = new TrackLinkRequest(12345L, "https://github.com/user/repo", List.of("work"));

        when(validator.validate(request)).thenReturn(Collections.emptySet());

        validationService.validateAndThrow(request);
    }

    @Test
    @DisplayName("Валидация невалидного объекта должна выбрасывать ValidationException")
    void testValidateInvalidObject() {
        TrackLinkRequest request = new TrackLinkRequest(-1L, "", List.of("!@#"));

        @SuppressWarnings("unchecked")
        ConstraintViolation<TrackLinkRequest> violation = mock(ConstraintViolation.class);
        when(violation.getMessage()).thenReturn("Некорректное значение");

        Set<ConstraintViolation<TrackLinkRequest>> violations = Set.of(violation);
        when(validator.validate(request)).thenReturn(violations);

        assertThatThrownBy(() -> validationService.validateAndThrow(request)).isInstanceOf(ValidationException.class);
    }

    @Test
    @DisplayName("validateWithDetails для валидного объекта возвращает valid результат")
    void testValidateWithDetailsValid() {
        TrackLinkRequest request = new TrackLinkRequest(12345L, "https://github.com/user/repo", List.of("work"));

        when(validator.validate(request)).thenReturn(Collections.emptySet());

        ValidationResult result = validationService.validateWithDetails(request);

        assertThat(result.isValid()).isTrue();
        assertThat(result.isInvalid()).isFalse();
    }

    @Test
    @DisplayName("validateWithDetails для невалидного объекта возвращает invalid результат с сообщением")
    void testValidateWithDetailsInvalid() {
        TrackLinkRequest request = new TrackLinkRequest(-1L, "", List.of("!@#"));

        @SuppressWarnings("unchecked")
        ConstraintViolation<TrackLinkRequest> violation = mock(ConstraintViolation.class);
        when(violation.getPropertyPath()).thenReturn(mock(jakarta.validation.Path.class));
        when(violation.getPropertyPath().toString()).thenReturn("chatId");
        when(violation.getMessage()).thenReturn("должно быть больше 0");

        Set<ConstraintViolation<TrackLinkRequest>> violations = Set.of(violation);
        when(validator.validate(request)).thenReturn(violations);

        ValidationResult result = validationService.validateWithDetails(request);

        assertThat(result.isValid()).isFalse();
        assertThat(result.isInvalid()).isTrue();
        assertThat(result.getMessage()).isNotNull();
        assertThat(result.getDetailedMessage()).isNotNull();
        assertThat(result.getMessage()).contains("должно быть больше 0");
        assertThat(result.getDetailedMessage()).contains("Поле 'chatId'");
    }
}
