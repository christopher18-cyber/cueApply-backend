package com.genius.cueApply.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.web.client.RestClient;

@Configuration
public class AgentClientConfig {

    @Bean
    @Primary
    public RestClient agentRestClient(
            @Value("${cueapply.agent.base-url:http://127.0.0.1:8000}") String baseUrl,
            @Value("${cueapply.agent.internal-api-key:}") String internalApiKey
    ) {
        RestClient.Builder builder = RestClient.builder().baseUrl(baseUrl);
        if (internalApiKey != null && !internalApiKey.isBlank()) {
            builder.defaultHeader("X-Internal-Api-Key", internalApiKey);
        }
        return builder.build();
    }
}