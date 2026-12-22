package by.javaguru.users.data;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.r2dbc.test.autoconfigure.DataR2dbcTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.r2dbc.core.DatabaseClient;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.UUID;

//  Частично загружает из контекста что нужно для тестирования реактивного взаимодействия с БД, но не более.
//  Загружается:
//  -   DatabaseClient
//  -   Транзакции (reactive) R2dbcTransactionManager, @Transactional
//  -   R2dbcAutoConfiguration…
//  -   R2DBC-инфраструктура (ConnectionFactory, R2dbcEntityTemplate, UserRepository)
//  -   @Table, @Column, @Id и маппинг сущностей
//  НЕ загружается:
//  -   WebFlux, @RestController
//  -   Security (SecurityWebFilterChain, UserDetailsService, JwtFilter)
//  -   @Component, @Service, @Configuration (если не касается R2DBC)
//  -   Flyway (он JDBC-based)
@DataR2dbcTest
//  Для @TestInstance по умолчанию TestInstance.Lifecycle.PER_METHOD.
//  Но здесь сделаем TestInstance.Lifecycle.PER_CLASS.
//  Тогда @BeforeAll будет выполнен 1 раз и не надо его делать static.
//  TimMax: зачем??? Вместо этого можно было сделать static для @BeforeAll и @AfterAll так:
//      @AfterAll
//      static void setUp(@Autowired DatabaseClient databaseClient)
//      и
//      @AfterAll
//      static void tearDown(@Autowired DatabaseClient databaseClient)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class UserRepositoryPaginationTest {

    @Autowired
    private DatabaseClient databaseClient;

    @Autowired
    private UserRepository userRepository;

    //  Подчистим результаты после теста.
    @AfterAll
    void tearDown() {
        databaseClient.sql("TRUNCATE TABLE users")
                .then()
                .as(StepVerifier::create)
                .verifyComplete();
    }

    @Test
    void findAllByPageable_shouldReturnCorrectPages() {
        //  Вставляем 3 пользователя
        Mono<Void> seed = Mono.when(
                insertUser(UUID.randomUUID(), "A", "A", "a@mail.com", "pass"),
                insertUser(UUID.randomUUID(), "B", "B", "b@mail.com", "pass"),
                insertUser(UUID.randomUUID(), "C", "C", "c@mail.com", "pass")
        );

        //  page 0 size 2 -> 2 элемента
        StepVerifier.create(
                        seed.thenMany(userRepository.findAllBy(PageRequest.of(0, 2)))
                )
                .expectNextCount(2)
                .verifyComplete();

        //  page 1 size 2 -> 1 элемент
        StepVerifier.create(
                        userRepository.findAllBy(PageRequest.of(1, 2))
                )
                .expectNextCount(1)
                .verifyComplete();
    }

    private Mono<Void> insertUser(UUID id, String firstName, String lastName, String email, String password) {
        //  Подстрой названия колонок под вашу схему (пример типовой)
        return databaseClient.sql("""
                        INSERT INTO users(id, first_name, last_name, email, password)
                        VALUES (:id, :fn, :ln, :email, :pwd)
                        """)
                .bind("id", id)
                .bind("fn", firstName)
                .bind("ln", lastName)
                .bind("email", email)
                .bind("pwd", password)
                .fetch()
                .rowsUpdated()
                .then();
    }

}
