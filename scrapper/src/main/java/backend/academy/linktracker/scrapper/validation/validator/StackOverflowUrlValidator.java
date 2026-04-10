package backend.academy.linktracker.scrapper.validation.validator;

import backend.academy.linktracker.scrapper.properties.ValidationProperties;
import backend.academy.linktracker.scrapper.validation.StackOverflowUrl;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class StackOverflowUrlValidator implements ConstraintValidator<StackOverflowUrl, String> {

    private final ValidationProperties properties;

    @Override
    public boolean isValid(String url, ConstraintValidatorContext context) {
        if (url == null) {
            return true;
        }

        boolean isValid = Pattern.compile(properties.getStackoverflow().getUrlPattern())
                .matcher(url)
                .matches();

        if (!isValid) {
            log.atWarn()
                    .setMessage("Невалидный формат ссылки StackOverflow")
                    .addKeyValue("link", url)
                    .log();

            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate("Некорректный StackOverflow URL. Ожидается: "
                            + properties.getStackoverflow().getExampleUrl())
                    .addConstraintViolation();
        }

        return isValid;
    }
}
