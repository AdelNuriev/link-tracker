package backend.academy.linktracker.scrapper.properties;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.kafka")
public class AppKafkaProperties {
    private String bootstrapServers;
    private String schemaRegistryUrl;
    private String linkUpdatesTopic;
    private int concurrency = 1;
}
