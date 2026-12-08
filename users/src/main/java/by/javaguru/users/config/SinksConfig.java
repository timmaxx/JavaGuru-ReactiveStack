package by.javaguru.users.config;

import by.javaguru.users.service.dto.UserAuditEvent;
import by.javaguru.users.service.dto.UserDto;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import reactor.core.publisher.Sinks;

@Configuration
public class SinksConfig {

    //  Let’s define another bean. It will be used in the service.
    @Bean
    public Sinks.Many<UserAuditEvent> auditSink() {
        return Sinks.many().multicast().onBackpressureBuffer();
    }

    @Bean
    public Sinks.Many<UserDto> userSink() {
        return Sinks.many().multicast().onBackpressureBuffer();
    }

}
