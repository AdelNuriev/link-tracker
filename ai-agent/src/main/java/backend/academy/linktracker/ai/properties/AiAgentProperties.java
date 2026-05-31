package backend.academy.linktracker.ai.properties;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "ai-agent")
public class AiAgentProperties {
    private FilteringConfig filtering = new FilteringConfig();
    private SummarizationConfig summarization = new SummarizationConfig();

    @Getter
    @Setter
    public static class FilteringConfig {
        private List<String> stopWords = new ArrayList<>();
        private List<String> excludedAuthors = new ArrayList<>();
        private int minLength;
    }

    @Getter
    @Setter
    public static class SummarizationConfig {
        private int threshold;
        private AiProvider aiProvider;
        private String apiKey;
        private String modelUrl;
    }

    public enum AiProvider {
        MOCK, HUGGING_FACE, YANDEX_GPT
    }
}
