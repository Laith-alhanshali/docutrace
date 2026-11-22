package com.laith.docutrace.llm;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
public class OllamaClientConfig {

    @Bean
    public RestClient ollamaRestClient(RestClient.Builder builder, OllamaProperties ollamaProperties) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))   // Ollama is local: if it doesn't accept in 5 s, it's down
                .build();

        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(ollamaProperties.timeout());

        return builder
                .baseUrl(ollamaProperties.baseUrl())
                .requestFactory(requestFactory)
                .build();
    }
}
