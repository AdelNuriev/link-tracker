package backend.academy.linktracker.scrapper;

import backend.academy.linktracker.scrapper.properties.*;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableConfigurationProperties({
    SchedulerProperties.class,
    ValidationProperties.class,
    AppKafkaProperties.class,
    BotProperties.class,
    ValkeyProperties.class,
    ResilienceProperties.class
})
@EnableScheduling
public class ScrapperApplication {
    public static void main(String[] args) {
        SpringApplication.run(ScrapperApplication.class, args);
    }
}
