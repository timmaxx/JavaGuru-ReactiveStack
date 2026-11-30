package by.javaguru.webclient.demo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {

    @Bean
    public WebClient webClient() {
        return WebClient.builder()
                //  photo-albums microservice address.
                //  I think it would be better to remove the constants and define them in a configuration file.
                .baseUrl("http://localhost:8084")
                .build();
    }

}
