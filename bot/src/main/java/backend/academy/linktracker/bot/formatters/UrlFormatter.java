package backend.academy.linktracker.bot.formatters;

import org.springframework.stereotype.Component;
import java.net.MalformedURLException;
import java.net.URL;

@Component
public class UrlFormatter {

    public String format(String url) {
        try {
            URL parsedUrl = new URL(url);
            return parsedUrl.getProtocol() + "://" + parsedUrl.getHost() + parsedUrl.getPath();
        } catch (MalformedURLException e) {
            return url;
        }
    }

    public String normalize(String url) {
        if (url == null) return null;

        String normalized = url.trim();

        if (!normalized.startsWith("http://") && !normalized.startsWith("https://")) {
            normalized = "https://" + normalized;
        }

        return normalized;
    }
}
