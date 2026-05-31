package backend.academy.linktracker.ai.client;

import backend.academy.linktracker.ai.properties.AiAgentProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Slf4j
@Component
@RequiredArgsConstructor
public class HuggingFaceClient {

    private final AiAgentProperties properties;
    private final RestTemplate restTemplate = new RestTemplate();

    public String summarize(String text) {
        String apiKey = properties.getSummarization().getApiKey();
        String modelUrl = properties.getSummarization().getModelUrl();

        if (apiKey == null || apiKey.isEmpty()) {
            log.atWarn()
                    .setMessage("API ключ Hugging Face не настроен, используется заглушка")
                    .log();
            return summarizeMock(text);
        }

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("Authorization", "Bearer " + apiKey);
            headers.set("Content-Type", "application/json");

            String requestBody = String.format("{\"inputs\": \"%s\"}", escapeJson(text));

            HttpEntity<String> entity = new HttpEntity<>(requestBody, headers);
            ResponseEntity<String> response = restTemplate.exchange(
                    modelUrl,
                    HttpMethod.POST,
                    entity,
                    String.class
            );

            if (response.getBody() != null) {
                log.atDebug()
                        .setMessage("Суммаризация через Hugging Face API выполнена")
                        .addKeyValue("originalLength", text.length())
                        .log();
                // Parse response - simplified
                return parseSummary(response.getBody());
            }

        } catch (Exception e) {
            log.atError()
                    .setMessage("Ошибка при вызове Hugging Face API")
                    .setCause(e)
                    .log();
        }

        return summarizeMock(text);
    }

    private String summarizeMock(String text) {
        int threshold = properties.getSummarization().getThreshold();
        if (text.length() <= threshold) {
            return text;
        }
        return text.substring(0, threshold) + "...";
    }

    private String escapeJson(String text) {
        return text.replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
    }

    private String parseSummary(String response) {
        try {
            // Simple parsing - assuming response format [{"summary_text": "..."}]
            int startIndex = response.indexOf("\"summary_text\":\"") + 16;
            int endIndex = response.indexOf("\"}", startIndex);
            if (startIndex > 16 && endIndex > startIndex) {
                return response.substring(startIndex, endIndex);
            }
        } catch (Exception e) {
            log.atWarn()
                    .setMessage("Не удалось распарсить ответ Hugging Face")
                    .setCause(e)
                    .log();
        }
        return response;
    }
}
