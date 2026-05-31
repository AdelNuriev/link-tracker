package backend.academy.linktracker.scrapper.testcontainer;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.DockerImageName;

@Slf4j
@TestConfiguration
public class ValkeyTestContainerConfiguration {

    private static final String VALKEY_IMAGE = "valkey/valkey:8.0.2-alpine";

    @Bean(destroyMethod = "stop")
    @Primary
    public GenericContainer<?> valkeyContainer() {
        GenericContainer<?> container = new GenericContainer<>(DockerImageName.parse(VALKEY_IMAGE))
                .withExposedPorts(6379)
                .waitingFor(Wait.forLogMessage(".*Ready to accept connections.*", 1))
                .withCommand("valkey-server --appendonly no");

        container.start();

        String nodes = "localhost:" + container.getMappedPort(6379);
        System.setProperty("app.valkey.cluster.nodes", nodes);

        log.atInfo()
                .setMessage("Valkey Testcontainer запущен")
                .addKeyValue("nodes", nodes)
                .log();

        return container;
    }
}
