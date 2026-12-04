package by.javaguru.users.config;

import by.javaguru.users.service.dto.UserDto;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import reactor.core.publisher.Sinks;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Configuration
public class SinksConfig {

    //  Определим карту, элементами которой будут userId и Sink.
    @Bean
    public Map<String, Sinks.Many<UserDto>> uuidManyMap() {
        return new ConcurrentHashMap<>();
    }

    @Bean
    public Sinks.Many<UserDto> userSink() {
        return Sinks.many().multicast().onBackpressureBuffer();
    }

}
