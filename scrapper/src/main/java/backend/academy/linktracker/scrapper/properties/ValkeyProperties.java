package backend.academy.linktracker.scrapper.properties;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.valkey")
public class ValkeyProperties {
    private Cluster cluster = new Cluster();
    private Cache cache = new Cache();

    @Getter
    @Setter
    public static class Cluster {
        private List<String> nodes = new ArrayList<>();
    }

    @Getter
    @Setter
    public static class Cache {
        private Duration ttl = Duration.ofSeconds(60);
        private int maxIdleConnections = 8;
        private int minIdleConnections = 2;
        private Duration connectionTimeout = Duration.ofMillis(5000);
        private Duration commandTimeout = Duration.ofMillis(2000);
    }
}
