package backend.academy.linktracker.scrapper.exceptions.stackoverflow;

import java.io.Serial;
import java.nio.charset.Charset;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.client.RestClientResponseException;

public class StackOverflowServerException extends RestClientResponseException {
    @Serial
    private static final long serialVersionUID = 1L;

    public StackOverflowServerException(
            HttpStatusCode statusCode,
            @Nullable HttpHeaders headers,
            byte @Nullable [] responseBody,
            @Nullable Charset responseCharset) {
        super(
                "StackOverflow API ошибка со стороны сервера",
                statusCode,
                statusCode.toString(),
                headers,
                responseBody,
                responseCharset);
    }
}
