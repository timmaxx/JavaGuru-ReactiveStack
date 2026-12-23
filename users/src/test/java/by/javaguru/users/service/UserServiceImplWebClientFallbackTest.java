package by.javaguru.users.service;

import by.javaguru.users.data.UserEntity;
import by.javaguru.users.data.UserRepository;
import by.javaguru.users.service.dto.AlbumDto;
import by.javaguru.users.service.dto.UserDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.UUID;
import java.util.function.Function;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceImplWebClientFallbackTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @Mock
    private WebClient webClient;

    //  Звенья fluent chain WebClient:
    @Mock
    //  TimMax: У автора было так. Но так не компилировалось.
    //  private WebClient.RequestHeadersUriSpec<?> requestHeadersUriSpec;
    private WebClient.RequestHeadersUriSpec requestHeadersUriSpec;

    @Mock
    //  TimMax: У автора было так. Но так не компилировалось.
    //  private WebClient.RequestHeadersSpec<?> requestHeadersSpec;
    private WebClient.RequestHeadersSpec requestHeadersSpec;

    @Mock
    private WebClient.ResponseSpec responseSpec;

    @InjectMocks
    //  Убедись что конструктор совпадает (repo, mapper, webClient, ...)
    private UserServiceImpl userService;

    @Test
    void testGetUserById_includeAlbums_webClientFails_shouldReturnUserWithoutAlbums() {
        UUID userId = UUID.randomUUID();
        String jwt = "Bearer test.jwt.token";

        //  Entity -> DTO
        UserEntity entity = UserEntity.builder()
                .id(userId)
                .email("u@mail.com")
                .password("encoded")
                .build();

        UserDto dto = new UserDto();
        dto.setId(userId);
        dto.setEmail("u@mail.com");
        //  Важно: в результате должно остаться null/пусто.
        dto.setAlbums(null);

        when(userRepository.findById(userId)).thenReturn(Mono.just(entity));
        when(userMapper.userEntityToUserDto(entity)).thenReturn(dto);

        //  мок WebClient цепочки:
        when(webClient.get()).thenReturn(requestHeadersUriSpec);

        //  uri(Function<UriBuilder, URI>) – в тестах проще any(Function.class)
        when(requestHeadersUriSpec.uri(any(Function.class))).thenReturn(requestHeadersSpec);

        //  header("Authorization", jwt)
        when(requestHeadersSpec.header(eq("Authorization"), anyString())).thenReturn(requestHeadersSpec);

        when(requestHeadersSpec.retrieve()).thenReturn(responseSpec);

        //  onStatus(...) возвращает тот же responseSpec (два раза)
        when(responseSpec.onStatus(any(), any())).thenReturn(responseSpec);

        //  bodyToFlux падает
        when(responseSpec.bodyToFlux(eq(AlbumDto.class)))
                .thenReturn(Flux.error(new RuntimeException("albums service down")));

        //  ACT
        StepVerifier.create(userService.getUserById(userId, true, jwt))
                .expectNextMatches(result -> {
                    //  "идеальная" проверка: пользователь вернулся, но albums не заполнены.
                    return result != null
                            && userId.equals(result.getId())
                            && (result.getAlbums() == null || result.getAlbums().isEmpty());
                })
                .verifyComplete();

        verify(webClient, times(1)).get();
        verify(responseSpec, times(1)).bodyToFlux(eq(AlbumDto.class));
    }

}
