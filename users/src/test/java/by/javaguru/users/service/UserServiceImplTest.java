package by.javaguru.users.service;

import by.javaguru.users.data.UserEntity;
import by.javaguru.users.data.UserRepository;
import by.javaguru.users.service.dto.AlbumDto;
import by.javaguru.users.service.dto.CreateUserDto;
import by.javaguru.users.service.dto.UserDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Sinks;
import reactor.test.StepVerifier;

import java.util.UUID;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

//  Чтобы @Mock могли работать.
@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    //  Эти тесты будем делать ещё более изолированными. И даже SpringFramework исключать из тестирования.

    //  Поэтому сделаем заглушки на объекты.
    //  Эта аннотация не из SpringFramework.
    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private WebClient webClient;

    private UserMapper userMapper;

    private Sinks.Many<UserDto> userSink;

    private UserServiceImpl userService;

    @BeforeEach
    //  Инициализируем переменные, которые мы не меняли на заглушки.
    void setUP() {
        userMapper = Mappers.getMapper(UserMapper.class);
        userSink = Sinks.many().multicast().onBackpressureBuffer();
        userService = new UserServiceImpl(userRepository, userMapper, passwordEncoder, userSink, webClient);
    }

    @Test
    //  Именование тестового метода. Состоит из трёх частей:
    //  1. Что тестируем - testCreateUser
    //  2. Какие входные данные - withValidRequest
    //  3. Что ожидаем получить - returns CreatedUserDetails
    void testCreateUser_withValidRequest_returnsCreatedUserDetails() {

        //  Arrange
        CreateUserDto createUserDto = new CreateUserDto(
                "Андрей",
                "Борисов",
                "javaguru.by@gmail.com",
                "qwertyuiop");

        UserEntity savedEntity = new UserEntity(
                UUID.randomUUID(),
                createUserDto.getFirstName(),
                createUserDto.getLastName(),
                createUserDto.getEmail(),
                createUserDto.getPassword()
        );

        //  Кодировать пароль нам не нужно,
        when(passwordEncoder.encode(any()))
                //  поэтому при кодировании будем возвращать константную строку (stub - заглушка).
                .thenReturn("encodedPassword");

        //  Когда у userRepository будет вызываться метод save с параметром UserEntity,
        when(userRepository.save(any(UserEntity.class)))
                //  будем возвращать savedEntity (stub - заглушка).
                .thenReturn(Mono.just(savedEntity));

        //  Act
        Mono<UserDto> result = userService.createUser(Mono.just(createUserDto));

        //  Assert
        //  StepVerifier - класс, использующийся для неблокирующего реактивного стека.
        StepVerifier.create(result)
                //  Ожидаем прихода элемента.
                .expectNextMatches(
                        //  И сравниваем полученный и ожидаемый элементы по полям.
                        userDto -> userDto.getId().equals(savedEntity.getId()) &&
                        userDto.getFirstName().equals(savedEntity.getFirstName()) &&
                        userDto.getLastName().equals(savedEntity.getLastName()) &&
                        userDto.getEmail().equals(savedEntity.getEmail()))
                //  Убеждаемся, что поток был успешно завершён.
                .verifyComplete();

        //  Проверим, что userRepository был вызван ровно 1 раз
        verify(userRepository, times(1)).save(any(UserEntity.class));
    }

    @Test
    void testCreateUser_withValidRequest_EmitsEventToSink() {
        //  Arrange
        CreateUserDto createUserDto = new CreateUserDto(
                "Андрей",
                "Борисов",
                "javaguru.by@gmail.com",
                "qwertyuiop");

        UserEntity savedEntity = new UserEntity();
        savedEntity.setId(UUID.randomUUID());
        savedEntity.setFirstName("Андрей");
        savedEntity.setLastName("Борисов");
        savedEntity.setEmail("javaguru.by@gmail.com");
        savedEntity.setPassword("encodedPassword");

        when(passwordEncoder.encode(any())).thenReturn("encodedPassword");
        when(userRepository.save(any(UserEntity.class))).thenReturn(Mono.just(savedEntity));

        //  Subscribe to the sink before triggering the service call.
        Flux<UserDto> sinkFlux = userSink.asFlux();

        //  Act & Assert
        StepVerifier.create(
                        userService.createUser(Mono.just(createUserDto))
                                .thenMany(userSink.asFlux().take(1))
                )
                .expectNextMatches(userDto ->
                        userDto.getId().equals(savedEntity.getId()) &&
                                userDto.getFirstName().equals(savedEntity.getFirstName()) &&
                                userDto.getLastName().equals(savedEntity.getLastName()) &&
                                userDto.getEmail().equals(savedEntity.getEmail())
                )
                .verifyComplete();
    }

    @Test
    void testGetUserById_withExistingUser_returnsUserDto() {
        //  Arrange
        UUID userId = UUID.randomUUID();
        UserEntity userEntity = new UserEntity();
        userEntity.setId(userId);
        userEntity.setFirstName("Андрей");
        userEntity.setLastName("Борисов");
        userEntity.setEmail("test@test.com");

        when(userRepository.findById(userId)).thenReturn(Mono.just(userEntity));

        //  Act
        Mono<UserDto> result = userService.getUserById(userId, null, "jwt-token");

        //  Assert
        StepVerifier.create(result)
                .expectNextMatches(userDto -> userDto.getId().equals(userId) &&
                        userDto.getFirstName().equals(userEntity.getFirstName()) &&
                        userDto.getLastName().equals(userEntity.getLastName()) &&
                        userDto.getEmail().equals(userEntity.getEmail()) &&
                        userDto.getAlbums() == null)
                .verifyComplete();

        //  Verify that findById() method was called once.
        verify(userRepository, times(1)).findById(userId);

        //  Verify that WebClient is not invoked when include is null.
        verify(webClient, never()).get();
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void testGetUserById_withIncludeAlbums_returnsAlbums() {
        //  Arrange
        UUID userId = UUID.randomUUID();
        String jwt = "valid-jwt";

        //  1. Setup UserEntity
        UserEntity userEntity = new UserEntity();
        userEntity.setId(userId);
        userEntity.setFirstName("Андрей");
        userEntity.setLastName("Борисов");
        userEntity.setEmail("test@test.com");
        userEntity.setPassword("encodedPassword");

        //  2. Mock repository response
        when(userRepository.findById(userId)).thenReturn(Mono.just(userEntity));

        //  3. Mock WebClient response with albums
        WebClient.RequestHeadersUriSpec getSpec = mock(WebClient.RequestHeadersUriSpec.class);
        WebClient.RequestHeadersSpec headersSpec = mock(WebClient.RequestHeadersSpec.class);
        WebClient.ResponseSpec responseSpec = mock(WebClient.ResponseSpec.class);

        when(webClient.get()).thenReturn(getSpec);
        when(getSpec.uri(any(Function.class))).thenReturn(headersSpec);
        when(headersSpec.header(eq("Authorization"), eq(jwt))).thenReturn(headersSpec);
        when(headersSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.onStatus(any(), any())).thenReturn(responseSpec);

        //  Explicitly return test albums
        AlbumDto album1 = new AlbumDto("album1", "Summer Vacation");
        AlbumDto album2 = new AlbumDto("album2", "Family Reunion");
        when(responseSpec.bodyToFlux(AlbumDto.class)).thenReturn(Flux.just(album1, album2));

        //  Act
        Mono<UserDto> result = userService.getUserById(userId, true, jwt);

        //  Assert: Verify albums are present.
        StepVerifier.create(result)
                .expectNextMatches(user -> {
                    //  Verify user details
                    assertEquals(userId, user.getId(), "User ID mismatch");
                    assertEquals(userEntity.getFirstName(), user.getFirstName(), "First name mismatch");
                    assertEquals(userEntity.getLastName(), user.getLastName(), "Last name mismatch");
                    assertEquals(userEntity.getEmail(), user.getEmail(), "Email mismatch");

                    //  Verify albums
                    assertNotNull(user.getAlbums(), "Albums list should not be null");
                    assertEquals(2, user.getAlbums().size(), "Incorrect number of albums");
                    assertEquals("Summer Vacation", user.getAlbums().get(0).getTitle());
                    assertEquals("Family Reunion", user.getAlbums().get(1).getTitle());
                    return true;
                })
                .verifyComplete();

        //  Verify repository call.
        verify(userRepository).findById(userId);
    }

}
