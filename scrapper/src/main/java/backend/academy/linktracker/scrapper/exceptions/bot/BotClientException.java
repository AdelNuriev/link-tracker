package backend.academy.linktracker.scrapper.exceptions.bot;

import java.io.Serial;
import java.nio.charset.Charset;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.client.RestClientResponseException;

public class BotClientException extends RestClientResponseException {
    @Serial
    private static final long serialVersionUID = 1L;

    public BotClientException(
            HttpStatusCode statusCode,
            @Nullable HttpHeaders headers,
            byte @Nullable [] responseBody,
            @Nullable Charset responseCharset) {
        super(
                "Ошибка бота на стороне клиента",
                statusCode,
                statusCode.toString(),
                headers,
                responseBody,
                responseCharset);
    }
}
