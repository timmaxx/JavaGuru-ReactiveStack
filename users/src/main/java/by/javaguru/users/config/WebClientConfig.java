package by.javaguru.users.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;

@Configuration
public class WebClientConfig {

    //  Instead of creating and initializing a constant here, let's define it in application.properties.
    //  !!! Why "base-url" instead of "baseUrl"? !!!
    //  I tried @Value("${baseUrl}"). That’s actually better — it provides syntax highlighting, and you can navigate to the definition using Ctrl+click.
    //  However, the author uses @Value("${base-url}"), and it works...
    //  !!! Try using "final" !!!
    //  It won't compile with "final". Here are a couple of options:
    //  - Option 1: Explicit constructor (without Lombok).
    //  - Option 2: Using Lombok (@RequiredArgsConstructor) — including a lombok.config file.
    @Value("${base-url}")
    private String baseUrl;

    @Bean
    public WebClient webClient() {
        return WebClient.builder()
                .baseUrl(baseUrl)
                //  Define default HTTP headers.
                .defaultHeaders(httpHeaders -> {
                    httpHeaders.setContentType(MediaType.APPLICATION_JSON);
                    httpHeaders.setAccept(List.of(MediaType.APPLICATION_JSON));
                })
                .build();
    }

}
