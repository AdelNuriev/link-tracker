package backend.academy.linktracker.scrapper.validation.validator;

import backend.academy.linktracker.scrapper.properties.ValidationProperties;
import backend.academy.linktracker.scrapper.validation.ValidStackOverflowQuestionId;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class StackOverflowQuestionIdValidator implements ConstraintValidator<ValidStackOverflowQuestionId, Long> {

    private final ValidationProperties properties;

    @Override
    public boolean isValid(Long questionId, ConstraintValidatorContext context) {
        if (questionId == null) {
            return false;
        }

        if (questionId < properties.getStackoverflow().getMinQuestionId()
                || questionId > properties.getStackoverflow().getMaxQuestionId()) {
            log.atWarn()
                    .setMessage("Значение длины номера вопроса StackOverflow не валидна")
                    .addKeyValue("questionId", questionId)
                    .log();
            return false;
        }

        return true;
    }
}
