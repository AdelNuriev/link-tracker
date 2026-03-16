package backend.academy.linktracker.bot.validation.validator;

import backend.academy.linktracker.bot.model.ValidationResult;
import jakarta.validation.ValidationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Component
public class ValidationService {

    private final Validator validator;

    public ValidationService() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            this.validator = factory.getValidator();
        }
    }

    public <T> void validateAndThrow(T object) throws ValidationException {
        Set<ConstraintViolation<T>> violations = validator.validate(object);
        if (!violations.isEmpty()) {
            String message = violations.stream()
                .map(ConstraintViolation::getMessage)
                .collect(Collectors.joining("\n"));

            log.atError()
                .setMessage("Валидация засбоила для объекта")
                .addKeyValue("object", object.getClass().getSimpleName())
                .addKeyValue("message", message)
                .log();
            log.atDebug()
                .setMessage("Детали невалидное объекта")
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
            String message = violations.stream()
                .map(ConstraintViolation::getMessage)
                .collect(Collectors.joining("\n"));

            String detailedMessage = violations.stream()
                .map(v -> String.format("Поле '%s': %s", v.getPropertyPath(), v.getMessage()))
                .collect(Collectors.joining("\n"));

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
}
