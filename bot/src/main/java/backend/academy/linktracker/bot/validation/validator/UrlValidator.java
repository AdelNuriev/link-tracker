package backend.academy.linktracker.bot.validation.validator;

import backend.academy.linktracker.bot.validation.ValidUrl;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.net.MalformedURLException;
import java.net.URISyntaxException;
import java.net.URL;

public class UrlValidator implements ConstraintValidator<ValidUrl, String> {

    private boolean allowLocalhost;
    private boolean allowIp;

    @Override
    public void initialize(ValidUrl annotation) {
        this.allowLocalhost = annotation.allowLocalhost();
        this.allowIp = annotation.allowIp();
    }

    @Override
    public boolean isValid(String url, ConstraintValidatorContext context) {
        if (url == null || url.trim().isEmpty()) {
            return false;
        }

        try {
            URL parsedUrl = new URL(url);
            parsedUrl.toURI();

            String protocol = parsedUrl.getProtocol();
            if (!protocol.equals("http") && !protocol.equals("https")) {
                return false;
            }

            String host = parsedUrl.getHost();
            if (host == null || host.isEmpty()) {
                return false;
            }

            if (!allowLocalhost && (host.equals("localhost") || host.equals("127.0.0.1"))) {
                return false;
            }

            return allowIp || !host.matches("^\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}$");

        } catch (MalformedURLException | URISyntaxException e) {
            return false;
        }
    }
}
