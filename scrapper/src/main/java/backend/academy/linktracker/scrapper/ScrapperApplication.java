package backend.academy.linktracker.scrapper;

import backend.academy.linktracker.scrapper.properties.AppKafkaProperties;
import backend.academy.linktracker.scrapper.properties.BotProperties;
import backend.academy.linktracker.scrapper.properties.SchedulerProperties;
import backend.academy.linktracker.scrapper.properties.ValidationProperties;
import backend.academy.linktracker.scrapper.properties.ValkeyProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties({
    SchedulerProperties.class,
    ValidationProperties.class,
    AppKafkaProperties.class,
    BotProperties.class,
    ValkeyProperties.class
})
public class ScrapperApplication {
    public static void main(String[] args) {
        SpringApplication.run(ScrapperApplication.class, args);
    }
}
