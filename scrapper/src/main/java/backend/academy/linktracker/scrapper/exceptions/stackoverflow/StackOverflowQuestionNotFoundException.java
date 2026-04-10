package backend.academy.linktracker.scrapper.exceptions.stackoverflow;

import java.io.Serial;
import java.nio.charset.Charset;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.RestClientResponseException;

public class StackOverflowQuestionNotFoundException extends RestClientResponseException {
    @Serial
    private static final long serialVersionUID = 1L;

    public StackOverflowQuestionNotFoundException(
            @Nullable HttpHeaders headers, byte @Nullable [] responseBody, @Nullable Charset responseCharset) {
        super(
                "Вопроса не найден",
                HttpStatus.NOT_FOUND,
                HttpStatus.NOT_FOUND.getReasonPhrase(),
                headers,
                responseBody,
                responseCharset);
    }
}
