package by.javaguru.users.service;

import by.javaguru.users.data.UserEntity;
import by.javaguru.users.data.UserRepository;
import by.javaguru.users.service.dto.UserDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Sinks;
import reactor.test.StepVerifier;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceImpl2Test {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private ExchangeFunction exchangeFunction;

    private WebClient webClient;

    private UserMapper userMapper;

    private Sinks.Many<UserDto> userSink;

    private UserServiceImpl userService;

    @BeforeEach
    void setUP() {
        userMapper = Mappers.getMapper(UserMapper.class);
        userSink = Sinks.many().multicast().onBackpressureBuffer();

        webClient = WebClient.builder()
                .exchangeFunction(exchangeFunction)
                .build();

        userService = new UserServiceImpl(userRepository, userMapper, passwordEncoder, userSink, webClient);
    }

    @Test
    void getUserById_WhenWebClientFails_ReturnsUserDtoWithoutAlbums() {
        //  Arrange.
        UUID userId = UUID.randomUUID();
        String jwt = "valid-jwt";

        //  Setup UserEntity.
        UserEntity userEntity = new UserEntity();
        userEntity.setId(userId);
        userEntity.setFirstName("Андрей");
        userEntity.setLastName("Борисов");
        userEntity.setEmail("test@test.com");

        //  Mock repository response
        when(userRepository.findById(userId)).thenReturn(Mono.just(userEntity));

        //  Mock exchangeFunction response (for webClient).
        when(exchangeFunction.exchange(any()))
                .thenReturn(Mono.error(new RuntimeException("External service unavailable")));

        //  Act
        Mono<UserDto> result = userService.getUserById(userId, true, jwt);

        //  Assert
        StepVerifier.create(result)
/*              //  Оба варианта проверяют одно и то же,
                //  но способ с assertNext гораздо лучше для отладки и защиты от NullPointerException.
                //  expectNextMatches — удобно использовать только для простых одиночных проверок.
                .expectNextMatches(userDto ->
                        userDto.getId().equals(userId) &&
                        userDto.getFirstName().equals(userEntity.getFirstName()) &&
                        userDto.getLastName().equals(userEntity.getLastName()) &&
                        userDto.getEmail().equals(userEntity.getEmail()) &&
                        userDto.getAlbums() == null)
*/
/*
                //  assertNext — стандарт для проверки сложных объектов с несколькими полями
                .assertNext(userDto -> {
                    assertThat(userDto.getId()).isEqualTo(userId);
                    assertThat(userDto.getFirstName()).isEqualTo(userEntity.getFirstName());
                    assertThat(userDto.getLastName()).isEqualTo(userEntity.getLastName());
                    assertThat(userDto.getEmail()).isEqualTo(userEntity.getEmail());
                    assertThat(userDto.getAlbums()).isNull();
                })
*/
                //  Ещё один вариант.
                //  В AssertJ для глубокого сравнения полей двух разных объектов (например, UserDto и UserEntity)
                //  без ручного перечисления каждого геттера используется метод .usingRecursiveComparison().
                //  Он автоматически сопоставит все одноимённые поля (id, firstName, lastName, email) и проверит их значения.
                .assertNext(userDto -> {
                    assertThat(userDto)
                            .usingRecursiveComparison()
                            //  игнорируем поле, которого нет в UserEntity
                            .ignoringFields("albums")
                            .isEqualTo(userEntity);
                    assertThat(userDto.getAlbums()).isNull();
                })
                .verifyComplete();

        //  Verify repository call.
        verify(userRepository).findById(userId);
    }

}
