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
            String message = getMessage(violations);

            log.atError()
                    .setMessage("Валидация засбоила для объекта")
                    .addKeyValue("object", object.getClass().getSimpleName())
                    .addKeyValue("message", message)
                    .log();
            log.atDebug()
                    .setMessage("Детали невалидного объекта")
                    .addKeyValue("object", object)
                    .log();

            throw new ValidationException(message);
        }

        log.atDebug()
                .setMessage("Валидация прошла для объекта")
                .addKeyValue("object", object.getClass().getSimpleName())
                .log();
    }

    public <T> ValidationResult validateWithDetails(T object) {
        Set<ConstraintViolation<T>> violations = validator.validate(object);

        if (!violations.isEmpty()) {
            String message = getMessage(violations);
            String detailedMessage = getDetailedMessage(violations);

            log.atError()
                    .setMessage("Валидация засбоила для объекта с детальным сообщением")
                    .addKeyValue("object", object.getClass().getSimpleName())
                    .addKeyValue("message", detailedMessage)
                    .log();
            log.atDebug()
                    .setMessage("Детали обработанного невалидного объекта")
                    .addKeyValue("object", object)
                    .log();

            return ValidationResult.invalid(message, detailedMessage);
        }

        log.atDebug()
                .setMessage("Валидация прошла успешно для объекта")
                .addKeyValue("object", object.getClass().getSimpleName())
                .log();
        return ValidationResult.valid();
    }

    private <T> String getMessage(Set<ConstraintViolation<T>> violations) {
        return violations.stream().map(ConstraintViolation::getMessage).collect(Collectors.joining("\n"));
    }

    private <T> String getDetailedMessage(Set<ConstraintViolation<T>> violations) {
        return violations.stream()
                .map(v -> String.format("Поле '%s': %s", v.getPropertyPath(), v.getMessage()))
                .collect(Collectors.joining("\n"));
    }
}
