package backend.academy.linktracker.scrapper.properties;

import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import java.util.List;

@Slf4j
@Getter
@Setter
@ConfigurationProperties(prefix = "app.validation")
public class ValidationProperties {
    private GithubPatterns github = new GithubPatterns();
    private StackoverflowPatterns stackoverflow = new StackoverflowPatterns();
    private List<String> supportedDomains;

    @Getter
    @Setter
    public static class GithubPatterns {
        private String urlPattern;
        private String exampleUrl;
        private String ownerPattern;
        private String repositoryPattern;
        private int minOwnerLength;
        private int maxOwnerLength;
        private int minRepositoryLength;
        private int maxRepositoryLength;
    }

    @Getter
    @Setter
    public static class StackoverflowPatterns {
        private String urlPattern;
        private String exampleUrl;
        private long minQuestionId;
        private long maxQuestionId;
    }
}
