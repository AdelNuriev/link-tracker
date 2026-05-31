package backend.academy.linktracker.scrapper.configuration;

import backend.academy.linktracker.scrapper.client.BotClient;
import backend.academy.linktracker.scrapper.client.ResilienceBotClient;
import backend.academy.linktracker.scrapper.properties.BotProperties;
import backend.academy.linktracker.scrapper.service.UpdateSender;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.web.client.RestClient;

@Configuration
public class BotClientConfiguration {

    @Bean
    public RestClient botRestClient(BotProperties properties) {
        return RestClient.builder().baseUrl(properties.getBaseUrl()).build();
    }

    @Bean
    public BotClient botClient(RestClient botRestClient) {
        return new BotClient(botRestClient);
    }

    @Bean
    @Primary
    public UpdateSender updateSender(ResilienceBotClient resilienceBotClient) {
        return resilienceBotClient;
    }
}
