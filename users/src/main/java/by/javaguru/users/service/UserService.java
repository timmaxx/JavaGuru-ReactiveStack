package by.javaguru.users.service;

import by.javaguru.users.service.dto.CreateUserDto;
import by.javaguru.users.service.dto.UserAuditEvent;
import by.javaguru.users.service.dto.UserDto;
import org.springframework.security.core.userdetails.ReactiveUserDetailsService;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface UserService extends ReactiveUserDetailsService {

    Mono<UserDto> createUser(Mono<CreateUserDto> createUserDtoMono);

    Mono<UserDto> getUserById(UUID id, Boolean isAlbum, String jwt);

    Flux<UserDto> findAll(int page, int limit);

    Flux<UserDto> streamUser();

    Flux<UserAuditEvent> streamUserMe();

}
