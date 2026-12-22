package by.javaguru.users.data;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.r2dbc.test.autoconfigure.DataR2dbcTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.r2dbc.core.DatabaseClient;
import reactor.core.publisher.Flux;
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
//  TimMax: зачем???
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class UserRepositoryTest {

    @Autowired
    private DatabaseClient databaseClient;

    @Autowired
    private UserRepository userRepository;

    //  @BeforeAll должен быть static, но см. выше.
    @BeforeAll
    void setUp() {
        UserEntity user1 = new UserEntity();
        user1.setId(UUID.randomUUID());
        user1.setFirstName("Андрей");
        user1.setLastName("Борисов");
        user1.setEmail("javaguru1.by@gmail.com");
        user1.setPassword("qwertyuiop");

        UserEntity user2 = new UserEntity();
        user2.setId(UUID.randomUUID());
        user2.setFirstName("Андрей");
        user2.setLastName("Борисов");
        user2.setEmail("javaguru2.by@gmail.com");
        user2.setPassword("qwertyuiop");

        UserEntity user3 = new UserEntity();
        user3.setId(UUID.randomUUID());
        user3.setFirstName("Андрей");
        user3.setLastName("Борисов");
        user3.setEmail("javaguru3.by@gmail.com");
        user3.setPassword("qwertyuiop");

        String insertSql =
                "INSERT INTO users " +
                        "(id, first_name, last_name, email, password) " +
                        "VALUES " +
                        "(:id, :firstName, :lastName, :email, :password)";

        //  Делаем поток из трех элементов.
        Flux.just(user1, user2, user3)
                //  Для каждого из user1, user2, user3 вызываем sql
                .concatMap(userEntity -> databaseClient.sql(insertSql)
                        //  И привязываем значения к полям.
                        .bind("id", userEntity.getId())
                        .bind("firstName", userEntity.getFirstName())
                        .bind("lastName", userEntity.getLastName())
                        .bind("email", userEntity.getEmail())
                        .bind("password", userEntity.getPassword())
                        //  Выполните SQL-запрос и получите результат, перейдя к этапу выполнения.
                        .fetch()
                        //  Получить количество обновленных строк.
                        .rowsUpdated())
                //  Не ждём, когда выполнится.
                .then()
                //  Проверяем, что всё успешно прошло.
                .as(StepVerifier::create)
                //  Проверяем, что весь Flux успешно завершился.
                .verifyComplete();
    }

    //  Подчистим результаты после теста.
    @AfterAll
    void tearDown() {
        databaseClient.sql("TRUNCATE TABLE users")
                .then()
                .as(StepVerifier::create)
                .verifyComplete();
    }

    @Test
    void testFindByEmail_withEmailThatExists_returnsMatchingUser() {
        //  Arrange
        String email = "javaguru1.by@gmail.com";

        //  Act Assert
        StepVerifier.create(userRepository.findByEmail(email))
                .expectNextMatches(userEntity -> userEntity.getEmail().equals(email))
                .verifyComplete();
    }

    @Test
    void testFindByEmail_withEmailThatDoesNotExist_returnsEmptyMono() {
        //  Arrange
        String nonExistentEmail = "nonexistent@example.com";

        //  Act & Assert
        StepVerifier.create(userRepository.findByEmail(nonExistentEmail))
                .expectNextCount(0)
                .verifyComplete();
    }

    @Test
    void testFindAllBy_WithPageRequestOf_0_2_returnsFluxWith2Elements() {
        //  Arrange
        Pageable pageable = PageRequest.of(0, 2);

        //  Act & Assert
        StepVerifier.create(userRepository.findAllBy(pageable))
                //  Expect exactly 2 items on the zero page.
                .expectNextCount(2)
                .verifyComplete();
    }

    @Test
    void testFindAllBy_WithPageRequestOf_1_2_returnsFluxWith1Element() {
        //  Arrange
        Pageable pageable = PageRequest.of(1, 2);

        //  Act & Assert
        StepVerifier.create(userRepository.findAllBy(pageable))
                //  Expect exactly 1 item on the first page.
                .expectNextCount(1)
                .verifyComplete();
    }

}
