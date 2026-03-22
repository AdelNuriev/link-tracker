package backend.academy.linktracker.scrapper.configuration;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;

@Configuration
@ConditionalOnProperty(name = "app.database.provider", havingValue = "jpa", matchIfMissing = true)
@ComponentScan(
    basePackages = "backend.academy.linktracker.scrapper.repository.orm",
    includeFilters = @ComponentScan.Filter(
        type = FilterType.REGEX,
        pattern = ".*Repository"
    )
)
public class JpaConfiguration {
}
