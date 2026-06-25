package ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.config;

import java.net.http.HttpClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

@Configuration
@EnableConfigurationProperties(DataLoadingProperties.class)
public class DataLoadingConfiguration {

    @Bean
    public HttpClient dataLoadingHttpClient(DataLoadingProperties properties) {
        return HttpClient.newBuilder()
                .connectTimeout(properties.getRequestTimeout())
                .build();
    }

    @Bean
    @ConditionalOnMissingBean
    public JsonMapper dataLoadingJsonMapper() {
        return JsonMapper.builder().build();
    }
}
