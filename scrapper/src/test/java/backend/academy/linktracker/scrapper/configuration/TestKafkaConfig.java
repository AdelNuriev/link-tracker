package backend.academy.linktracker.scrapper.configuration;

import backend.academy.linktracker.kafka.model.generated.LinkUpdate;
import backend.academy.linktracker.scrapper.properties.AppKafkaProperties;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import java.util.concurrent.CompletableFuture;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@TestConfiguration
public class TestKafkaConfig {

    @Bean
    @Primary
    @SuppressWarnings("unchecked")
    public KafkaTemplate<Long, LinkUpdate> mockKafkaTemplate() {
        KafkaTemplate<Long, LinkUpdate> mock = mock(KafkaTemplate.class);

        @SuppressWarnings("unchecked")
        CompletableFuture<SendResult<Long, LinkUpdate>> future = mock(CompletableFuture.class);

        when(mock.send(anyString(), anyLong(), any(LinkUpdate.class)))
            .thenReturn(future);

        return mock;
    }

    @Bean
    @Primary
    public AppKafkaProperties testAppKafkaProperties() {
        AppKafkaProperties props = new AppKafkaProperties();
        props.setBootstrapServers("localhost:9092");
        props.setSchemaRegistryUrl("http://localhost:8081");
        props.setLinkUpdatesTopic("test-link-updates");
        props.setConcurrency(1);
        return props;
    }
}
