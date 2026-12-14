package by.javaguru.users.controller;

import by.javaguru.users.service.UserService;
import by.javaguru.users.service.dto.CreateUserDto;
import by.javaguru.users.service.dto.UserDto;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

//  Аналог @WebMvcTest для реактивного стека.
//  @WebFluxTest
//      подгружает:
//          @Controller, @RestController
//          @ControllerAdvice
//          @WebFluxConfigurer
//          @WebFilter
//          @HttpMessageReader / Writer
//          @WebTestClient
//      не загружаются:
//          @Service
//          @Repository
//          @Component
//          DataSource / JPA / Mongo
//          Security (по умолчанию)
@WebFluxTest(UserController.class)
//  Если стоит задача проверять тесты с реальным секьюрити, то можем сделать импорт конфигурации для основного кода.
//  Если такой задачи нет, то без этого импорта.
//  Но если не проходит из-за проблем аутентификации, то тогда пишем свою конфигурацию и импортируем сюда.
//  А там делаем отключение CSRF и permitAll().
//  Попробуем сейчас  использовать конфигурацию для основного кода.
//  @Import(WebSecurity.class)
class UserControllerTest {

    //  Поскольку мы использовали WebSecurity.class, необходимо сделать такую заглушку.
    //@MockitoBean
    //ReactiveAuthenticationManager authenticationManager;

    //  Поскольку мы использовали WebSecurity.class, необходимо сделать такую заглушку.
    //@MockitoBean
    //JwtService jwtService;

    //  Подменим бин на заглушку.
    @MockitoBean
    private UserService userService;

    @Autowired
    //  Это класс, который не запускает реальный вэб-сервер, а будет только вызывать "ручку" контроллера.
    private WebTestClient webTestClient;

    @Test
    void testCreateUser_withValidRequest_returnsCreatedStatusAndUserDetails() {

        //  1й этап любого метода тестирования. Arrange - Подготовка входных данных для тестирования.
        CreateUserDto createUserDto = new CreateUserDto(
                "Андрей",
                "Борисов",
                "javaguru.by@gmail.com",
                "qwertyuiop");

        //  В реальной работе или при интеграционном тестировании userId генерируется в БД.
        UUID userId = UUID.randomUUID();
        //  Такая-же строка должна быть сгенерирована и в вызываемом коде.
        String expectedLocation = "/users/" + userId;

        //  Такая-же DTO должны быть получена и от вызываемого сервиса.
        UserDto expectedUserDto = new UserDto(
                userId, createUserDto.getFirstName(), createUserDto.getLastName(), createUserDto.getEmail(), null);

        //  Заявляем:
        //  "Когда будет вызван userService.createUser() и на вход будет передан Mono<CreateUserDto>,
        //  верни на выход expectedUserDto."
        //  Т.е. мы симулируем идеальное поведение userService.
        //  И мы проверяем логику работы только метода
        //  UserController :: public Mono<ResponseEntity<UserDto>> createUser(),
        //  а в работе сервиса ошибок быть не должно!
        //  Warning:(73, 45) Explicit type arguments can be inferred
        when(userService.createUser(Mockito.<Mono<CreateUserDto>>any()))
                .thenReturn(Mono.just(expectedUserDto));

        //  2й этап любого метода тестирования. Act - вызов тестируемого действия.
        //  Не запускаем реальный вэб-сервер.
        webTestClient
                //  А только вызываем "ручку" контроллера.
                .post()
                //  Адрес и порт не указываем, ведь реальный сервер не запускаем.
                .uri("/users")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(createUserDto)
                //  .exchange() - окончание 2го этапа Act.
                .exchange()
        //  3й этап любого метода тестирования. Act Assert - сравнение полученного результата из вызванного метода с ожидаемым.
                //  Ожидаем, что статус будет 201.
                .expectStatus().isCreated()
                //  Заголовок location должен быть ожидаемым (как expectedLocation).
                .expectHeader().location(expectedLocation)
                //  Тело должно быть определённого класса (UserDto.class).
                .expectBody(UserDto.class)
                //  Сравним полученный объект с ожидаемым по всем полям.
                //  TimMax: наверное можно сравнивать объекты одним вызовом, а не по всем полям?
                .value(response -> {
                    assertEquals(expectedUserDto.getId(), response.getId());
                    assertEquals(expectedUserDto.getFirstName(), response.getFirstName());
                    assertEquals(expectedUserDto.getLastName(), response.getLastName());
                    assertEquals(expectedUserDto.getEmail(), response.getEmail());
                });

        //  Проверим, что у userService вызывался ровно 1 раз метод createUser() с типом Mono<CreateUserDto>.
        //  Warning:(105, 58) Explicit type arguments can be inferred
        verify(userService, times(1)).createUser(Mockito.<Mono<CreateUserDto>>any());
    }

    @Test
        //  Теперь тест сработает: см. комментарии к
        //  UserController :: public Mono<ResponseEntity<UserDto>> createUser(
        //  @RequestBody @Valid Mono<CreateUserDto> createUserDto)
    void testCreateUser_withInvalidRequest_returnsBadRequest() {
        // Arrange
        CreateUserDto invalidRequest = new CreateUserDto(
                "Андрей",
                "Борисов",
                "javaguru.by@gmail.com",
                //  Именно из-за пароля (здесь он слишком мал) не должна пройти валидация.
                "qwerty");

        // Act & Assert
        webTestClient
                .post()
                .uri("/users")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(invalidRequest)
                .exchange()
                .expectStatus().isBadRequest();

        verify(userService, never()).createUser(any());
    }

    @Test
    void testCreateUser_withEmptyFirstName_returnsBadRequest() {
        // Arrange
        CreateUserDto invalidRequest = new CreateUserDto(
                "", // Empty first name
                "Борисов",
                "javaguru.by@gmail.com",
                "qwertyuiop"
        );

        // Act & Assert
        webTestClient
                .post()
                .uri("/users")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(invalidRequest)
                .exchange()
                .expectStatus().isBadRequest();

        verify(userService, never()).createUser(any());
    }

    @Test
    void testCreateUser_whenServiceThrowsException_returnsInternalServerErrorWithExpectedStructure() {
        // Arrange
        CreateUserDto validRequest = new CreateUserDto(
                "Андрей",
                "Борисов",
                "javaguru.by@gmail.com",
                "qwertyuiop");

        //  Смоделируем ситуацию, когда запрос валидный, но сервис возвращает исключение.
        when(userService.createUser(any()))
                .thenReturn(Mono.error(new RuntimeException("Service error")));

        // Act & Assert
        webTestClient
                .post()
                .uri("/users")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(validRequest)
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR)
                .expectBody()
                //  В вернувшемся JSON должно быть определённые поля с определёнными значениями:
                .jsonPath("$.instance").isEqualTo("/users")
                .jsonPath("$.status").isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR.value())
                .jsonPath("$.detail").isEqualTo("Service error");

        verify(userService, times(1)).createUser(any());
    }

}
