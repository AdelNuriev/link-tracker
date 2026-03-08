package backend.academy.linktracker.scrapper.configuration;

import backend.academy.linktracker.scrapper.client.GitHubClient;
import backend.academy.linktracker.scrapper.client.StackOverflowClient;
import backend.academy.linktracker.scrapper.properties.GithubProperties;
import backend.academy.linktracker.scrapper.properties.StackOverflowProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class ClientConfiguration {

    @Bean
    public RestClient gitHubRestClient() {
        return RestClient.builder().baseUrl("https://api.github.com").build();
    }

    @Bean
    public GitHubClient gitHubClient(RestClient gitHubRestClient, GithubProperties properties) {
        return new GitHubClient(gitHubRestClient, properties);
    }

    @Bean
    public RestClient stackOverflowRestClient() {
        return RestClient.builder().baseUrl("https://api.stackexchange.com/2.3").build();
    }

    @Bean
    public StackOverflowClient stackOverflowClient(
            RestClient stackOverflowRestClient, StackOverflowProperties properties) {
        return new StackOverflowClient(stackOverflowRestClient, properties);
    }
}
