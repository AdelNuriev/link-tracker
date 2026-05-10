package backend.academy.linktracker.bot.service;

import backend.academy.linktracker.bot.model.ValidationResult;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ValidationException;
import jakarta.validation.Validator;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ValidationService {

    private final Validator validator;

    public <T> void validateAndThrow(T object) throws ValidationException {
        Set<ConstraintViolation<T>> violations = validator.validate(object);
        if (!violations.isEmpty()) {
            String message =
                    violations.stream().map(ConstraintViolation::getMessage).collect(Collectors.joining("\n"));

            log.error(
                    "Ошибка валидации объекта без деталей {}: {}",
                    object.getClass().getSimpleName(),
                    message);
            throw new ValidationException(message);
        }

        log.debug(
                "Валидация объекта {} успешно пройдена без деталей",
                object.getClass().getSimpleName());
    }

    public <T> ValidationResult validateWithDetails(T object) {
        Set<ConstraintViolation<T>> violations = validator.validate(object);

        if (!violations.isEmpty()) {
            String message =
                    violations.stream().map(ConstraintViolation::getMessage).collect(Collectors.joining("\n"));

            String detailedMessage = violations.stream()
                    .map(v -> String.format("Поле '%s': %s", v.getPropertyPath(), v.getMessage()))
                    .collect(Collectors.joining("\n"));

            log.error("Ошибка валидации объекта {}: {}", object.getClass().getSimpleName(), detailedMessage);
            return ValidationResult.invalid(message, detailedMessage);
        }

        log.debug("Валидация объекта {} успешно пройдена", object.getClass().getSimpleName());
        return ValidationResult.valid();
    }
}
