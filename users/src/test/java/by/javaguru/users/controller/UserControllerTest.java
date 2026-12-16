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

@WebFluxTest(UserController.class)
class UserControllerTest {

    //  Эта аннотация от SpringFramework, поэтому такой вид тестирования может показаться не юнит-тестами,
    //  а интеграционным. Формально так и есть. Но исходя из того, что проект написан для SpringFramework,
    //  такие тесты всё-же можно считать юнит-тестами.
    @MockitoBean
    private UserService userService;

    //  Эта аннотация тоже от SpringFramework, см. выше.
    @Autowired
    private WebTestClient webTestClient;

    @Test
    void testCreateUser_withValidRequest_returnsCreatedStatusAndUserDetails() {

        // Arrange
        CreateUserDto createUserDto = new CreateUserDto(
                "Андрей",
                "Борисов",
                "javaguru.by@gmail.com",
                "qwertyuiop");

        UUID userId = UUID.randomUUID();
        String expectedLocation = "/users/" + userId;

        UserDto expectedUserDto = new UserDto(
                userId, createUserDto.getFirstName(), createUserDto.getLastName(), createUserDto.getEmail(), null);

        when(userService.createUser(Mockito.<Mono<CreateUserDto>>any()))
                .thenReturn(Mono.just(expectedUserDto));

        // Act Assert
        webTestClient
                .post()
                .uri("/users")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(createUserDto)
                .exchange()
                .expectStatus().isCreated()
                .expectHeader().location(expectedLocation)
                .expectBody(UserDto.class)
                .value(response -> {
                    assertEquals(expectedUserDto.getId(), response.getId());
                    assertEquals(expectedUserDto.getFirstName(), response.getFirstName());
                    assertEquals(expectedUserDto.getLastName(), response.getLastName());
                    assertEquals(expectedUserDto.getEmail(), response.getEmail());
                });

        verify(userService, times(1)).createUser(Mockito.<Mono<CreateUserDto>>any());
    }

    @Test
    void testCreateUser_withInvalidRequest_returnsBadRequest() {
        // Arrange
        CreateUserDto invalidRequest = new CreateUserDto(
                "Андрей",
                "Борисов",
                "javaguru.by@gmail.com",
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
                .jsonPath("$.instance").isEqualTo("/users")
                .jsonPath("$.status").isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR.value())
                .jsonPath("$.detail").isEqualTo("Service error");

        verify(userService, times(1)).createUser(any());
    }

}
