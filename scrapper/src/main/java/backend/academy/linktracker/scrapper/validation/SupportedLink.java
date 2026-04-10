package backend.academy.linktracker.scrapper.validation;

import backend.academy.linktracker.scrapper.validation.validator.SupportedLinkValidator;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = SupportedLinkValidator.class)
@Documented
public @interface SupportedLink {
    String message() default "Неподдерживаемый тип ссылки. Поддерживаются только GitHub и StackOverflow";

    boolean allowGitHub() default true;

    boolean allowStackOverflow() default true;

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
