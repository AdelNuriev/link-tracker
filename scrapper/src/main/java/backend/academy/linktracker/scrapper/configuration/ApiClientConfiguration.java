package backend.academy.linktracker.scrapper.configuration;

import backend.academy.linktracker.scrapper.client.GitHubClient;
import backend.academy.linktracker.scrapper.client.StackOverflowClient;
import backend.academy.linktracker.scrapper.properties.GithubProperties;
import backend.academy.linktracker.scrapper.properties.StackOverflowProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class ApiClientConfiguration {

    @Bean
    public RestClient gitHubRestClient(GithubProperties properties) {
        return RestClient.builder().baseUrl(properties.getApiBaseUrl()).build();
    }

    @Bean
    public GitHubClient gitHubClient(RestClient gitHubRestClient, GithubProperties properties) {
        return new GitHubClient(gitHubRestClient, properties);
    }

    @Bean
    public RestClient stackOverflowRestClient(StackOverflowProperties properties) {
        return RestClient.builder().baseUrl(properties.getApiBaseUrl()).build();
    }

    @Bean
    public StackOverflowClient stackOverflowClient(
            RestClient stackOverflowRestClient, StackOverflowProperties properties) {
        return new StackOverflowClient(stackOverflowRestClient, properties);
    }
}
