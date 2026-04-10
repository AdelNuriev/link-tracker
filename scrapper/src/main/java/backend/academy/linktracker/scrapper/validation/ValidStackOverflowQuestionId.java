package backend.academy.linktracker.scrapper.validation;

import backend.academy.linktracker.scrapper.validation.validator.StackOverflowQuestionIdValidator;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = StackOverflowQuestionIdValidator.class)
@Documented
public @interface ValidStackOverflowQuestionId {
    String message() default "Некорректный ID вопроса StackOverflow";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
