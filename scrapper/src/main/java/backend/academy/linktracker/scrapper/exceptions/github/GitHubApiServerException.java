package backend.academy.linktracker.scrapper.exceptions.github;

import java.io.Serial;
import java.nio.charset.Charset;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.client.RestClientResponseException;

public class GitHubApiServerException extends RestClientResponseException {
    @Serial
    private static final long serialVersionUID = 1L;

    public GitHubApiServerException(
            HttpStatusCode statusCode,
            @Nullable HttpHeaders headers,
            byte @Nullable [] responseBody,
            @Nullable Charset responseCharset) {
        super(
                "GitHub API ошибка со стороны сервера",
                statusCode,
                statusCode.toString(),
                headers,
                responseBody,
                responseCharset);
    }
}
