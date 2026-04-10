package backend.academy.linktracker.scrapper.validation;

import backend.academy.linktracker.scrapper.validation.validator.GitHubRepositoryValidator;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = GitHubRepositoryValidator.class)
@Documented
public @interface ValidGitHubRepository {
    String message() default "Некорректное имя владельца или репозитория GitHub";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
