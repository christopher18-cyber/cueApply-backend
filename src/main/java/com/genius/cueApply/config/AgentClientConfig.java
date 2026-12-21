package com.genius.cueApply.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.client.JdkClientHttpRequestFactory; // CHANGED
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient; // CHANGED

@Configuration
public class AgentClientConfig {

    @Bean
    @Primary
    public RestClient agentRestClient(
            @Value("${cueapply.agent.base-url:http://127.0.0.1:8000}") String baseUrl,
            @Value("${cueapply.agent.internal-api-key:}") String internalApiKey
    ) {
        // CHANGED: use HTTP/1.1, because uvicorn doesn't support Java's HTTP/2 upgrade
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .build();

        RestClient.Builder builder = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(new JdkClientHttpRequestFactory(httpClient));
        if (internalApiKey != null && !internalApiKey.isBlank()) {
            builder.defaultHeader("X-Internal-Api-Key", internalApiKey.trim());
        }
        return builder.build();
    }
}