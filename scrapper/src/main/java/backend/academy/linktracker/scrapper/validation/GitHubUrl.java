package backend.academy.linktracker.scrapper.validation;

import backend.academy.linktracker.scrapper.validation.validator.GitHubUrlValidator;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = GitHubUrlValidator.class)
@Documented
public @interface GitHubUrl {
    String message() default "Некорректный GitHub URL";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
