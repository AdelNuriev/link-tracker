package backend.academy.linktracker.bot.validation;

import backend.academy.linktracker.bot.validation.validator.UrlValidator;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = UrlValidator.class)
@Documented
public @interface ValidUrl {
    String message() default "Некорректный формат URL";

    boolean allowLocalhost() default true;

    boolean allowIp() default true;

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
