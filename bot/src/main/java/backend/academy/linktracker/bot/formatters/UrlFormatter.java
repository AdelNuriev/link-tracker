package backend.academy.linktracker.bot.formatters;

import org.springframework.stereotype.Component;
import java.net.MalformedURLException;
import java.net.URL;

@Component
public class UrlFormatter {

    public String format(String url) {
        try {
            URL parsedUrl = new URL(url);
            String protocol = parsedUrl.getProtocol();
            String host = parsedUrl.getHost();
            int port = parsedUrl.getPort();
            String path = parsedUrl.getPath();

            if (port != -1) {
                return protocol + "://" + host + ":" + port + path;
            }
            return protocol + "://" + host + path;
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
