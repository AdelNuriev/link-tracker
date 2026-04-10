package backend.academy.linktracker.scrapper.validation.validator;

import backend.academy.linktracker.scrapper.validation.SupportedLink;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.net.URL;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class SupportedLinkValidator implements ConstraintValidator<SupportedLink, String> {

    private boolean allowGitHub;
    private boolean allowStackOverflow;

    @Override
    public void initialize(SupportedLink annotation) {
        this.allowGitHub = annotation.allowGitHub();
        this.allowStackOverflow = annotation.allowStackOverflow();
    }

    @Override
    public boolean isValid(String url, ConstraintValidatorContext context) {
        if (url == null || url.trim().isEmpty()) {
            return false;
        }

        try {
            URL parsedUrl = new URL(url);
            String host = parsedUrl.getHost().toLowerCase();

            boolean isGitHub = host.contains("github.com");
            boolean isStackOverflow = host.contains("stackoverflow.com") || host.contains("stackexchange.com");

            if (!isGitHub && !isStackOverflow) {
                log.atWarn()
                        .setMessage("Неподдерживаемый тип ссылки")
                        .addKeyValue("host", host)
                        .addKeyValue("link", url)
                        .log();
                return false;
            }

            if (isGitHub && !allowGitHub) {
                log.atWarn()
                        .setMessage("GitHub ссылка не доступна")
                        .addKeyValue("link", url)
                        .log();
                return false;
            }

            if (isStackOverflow && !allowStackOverflow) {
                log.atWarn()
                        .setMessage("StackOverflow ссылка не доступна")
                        .addKeyValue("link", url)
                        .log();
                return false;
            }

            log.atDebug()
                    .setMessage("Валидация ссылки прошла успешно")
                    .addKeyValue("link", url)
                    .addKeyValue("host", host)
                    .log();
            return true;

        } catch (Exception e) {
            log.atError()
                    .setMessage("Невалидный формат ссылки")
                    .addKeyValue("link", url)
                    .setCause(e)
                    .log();
            return false;
        }
    }
}
