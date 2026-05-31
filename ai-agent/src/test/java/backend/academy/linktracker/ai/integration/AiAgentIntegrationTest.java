package backend.academy.linktracker.ai.integration;

import backend.academy.linktracker.ai.AiAgentApplication;
import backend.academy.linktracker.ai.model.RawLinkUpdate;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Testcontainers
@SpringBootTest(classes = AiAgentApplication.class)
@DirtiesContext
@DisplayName("Интеграционные тесты AI Agent")
class AiAgentIntegrationTest {

    private static final KafkaContainer KAFKA = new KafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:7.5.0"));

    @Autowired
    private KafkaTemplate<Long, Object> kafkaTemplate;

    @BeforeAll
    static void setUp() {
        KAFKA.start();
        System.setProperty("spring.kafka.bootstrap-servers", KAFKA.getBootstrapServers());
        System.setProperty("app.kafka.raw-topic", "link.raw-updates");
        System.setProperty("app.kafka.processed-topic", "link.processed-updates");
    }

    @Test
    @DisplayName("TC-1.1: Получение и обработка корректного сообщения")
    void testProcessValidMessage() throws Exception {
        RawLinkUpdate update = RawLinkUpdate.builder()
                .id(1L)
                .url("https://github.com/test/repo")
                .description("This is a valid update message that is long enough to pass filtering")
                .author("real-user")
                .tgChatIds(List.of(123L))
                .eventType("GITHUB")
                .createdAt(System.currentTimeMillis())
                .build();

        kafkaTemplate.send("link.raw-updates", 1L, update);

        TimeUnit.SECONDS.sleep(5);
    }
}
