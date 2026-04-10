package backend.academy.linktracker.scrapper.validation;

import backend.academy.linktracker.scrapper.validation.validator.StackOverflowUrlValidator;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = StackOverflowUrlValidator.class)
@Documented
public @interface StackOverflowUrl {
    String message() default "Некорректный StackOverflow URL";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
