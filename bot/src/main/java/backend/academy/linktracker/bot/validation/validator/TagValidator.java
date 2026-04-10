package backend.academy.linktracker.bot.validation.validator;

import backend.academy.linktracker.bot.validation.ValidTag;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.List;

public class TagValidator implements ConstraintValidator<ValidTag, List<String>> {

    private int maxTags;
    private int maxTagLength;

    @Override
    public void initialize(ValidTag annotation) {
        this.maxTags = annotation.maxTags();
        this.maxTagLength = annotation.maxTagLength();
    }

    @Override
    public boolean isValid(List<String> tags, ConstraintValidatorContext context) {
        if (tags == null) {
            return true;
        }

        if (tags.size() > maxTags) {
            return false;
        }

        return tags.stream()
                .allMatch(tag -> tag != null
                        && !tag.trim().isEmpty()
                        && tag.length() <= maxTagLength
                        && tag.matches("^[a-zA-Z0-9_\\-а-яА-Я]+$"));
    }
}
