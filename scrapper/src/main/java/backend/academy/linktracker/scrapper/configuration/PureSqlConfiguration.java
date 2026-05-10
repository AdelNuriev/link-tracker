package backend.academy.linktracker.scrapper.configuration;

import backend.academy.linktracker.scrapper.repository.pureSql.dataSource.DatabaseConnection;
import backend.academy.linktracker.scrapper.repository.pureSql.dataSource.DatabaseConnectionImpl;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(name = "app.database.provider", havingValue = "pure-sql")
public class PureSqlConfiguration {

    @Bean
    public DatabaseConnection databaseConnection(
            @Value("${spring.datasource.url}") String url,
            @Value("${spring.datasource.username}") String username,
            @Value("${spring.datasource.password}") String password) {
        return new DatabaseConnectionImpl(url, username, password);
    }
}
