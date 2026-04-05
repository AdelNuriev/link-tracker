package backend.academy.linktracker.bot.validation;

import backend.academy.linktracker.bot.validation.validator.TagValidator;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = TagValidator.class)
@Documented
public @interface ValidTag {
    String message() default "Некорректный формат тегов";

    int maxTags() default 10;

    int maxTagLength() default 30;

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
