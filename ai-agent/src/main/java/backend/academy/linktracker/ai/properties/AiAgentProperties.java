package backend.academy.linktracker.ai.properties;

import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "ai-agent")
public class AiAgentProperties {
    private FilteringConfig filtering = new FilteringConfig();
    private SummarizationConfig summarization = new SummarizationConfig();
    private PrioritizationConfig prioritization = new PrioritizationConfig();
    private GroupingConfig grouping = new GroupingConfig();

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

    @Getter
    @Setter
    public static class PrioritizationConfig {
        private List<String> highKeywords = new ArrayList<>();
        private List<String> lowKeywords = new ArrayList<>();
    }

    @Getter
    @Setter
    public static class GroupingConfig {
        private long windowMs;
    }

    public enum AiProvider {
        MOCK,
        HUGGING_FACE,
        YANDEX_GPT
    }

    public enum Priority {
        HIGH,
        MEDIUM,
        LOW;

        public static Priority max(Priority a, Priority b) {
            if (a == HIGH || b == HIGH) return HIGH;
            if (a == MEDIUM || b == MEDIUM) return MEDIUM;
            return LOW;
        }
    }
}
