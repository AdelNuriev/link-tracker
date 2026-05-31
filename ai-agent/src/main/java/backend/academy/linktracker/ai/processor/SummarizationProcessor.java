package backend.academy.linktracker.ai.processor;

import backend.academy.linktracker.ai.client.HuggingFaceClient;
import backend.academy.linktracker.ai.properties.AiAgentProperties;
import backend.academy.linktracker.ai.properties.AiAgentProperties.AiProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class SummarizationProcessor {

    private final AiAgentProperties properties;
    private final HuggingFaceClient huggingFaceClient;

    public String summarize(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }

        int threshold = properties.getSummarization().getThreshold();
        if (text.length() <= threshold) {
            log.atDebug()
                    .setMessage("Текст не требует суммаризации")
                    .addKeyValue("length", text.length())
                    .addKeyValue("threshold", threshold)
                    .log();
            return text;
        }

        log.atDebug()
                .setMessage("Текст требует суммаризации")
                .addKeyValue("originalLength", text.length())
                .addKeyValue("threshold", threshold)
                .log();

        AiProvider provider = properties.getSummarization().getAiProvider();
        String summarized;

        switch (provider) {
            case HUGGING_FACE:
                summarized = huggingFaceClient.summarize(text);
                break;
            case YANDEX_GPT:
                // TODO: Implement YandexGPT client
                summarized = summarizeMock(text);
                break;
            case MOCK:
            default:
                summarized = summarizeMock(text);
                break;
        }

        log.atDebug()
                .setMessage("Суммаризация выполнена")
                .addKeyValue("originalLength", text.length())
                .addKeyValue("summarizedLength", summarized.length())
                .addKeyValue("provider", provider)
                .log();

        return summarized;
    }

    private String summarizeMock(String text) {
        int threshold = properties.getSummarization().getThreshold();
        if (text.length() <= threshold) {
            return text;
        }
        return text.substring(0, threshold) + "...";
    }
}
