package com.example.app.support;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Base class for tests that need the real stack: a Spring context and a Postgres container.
 *
 * <p>Use it for {@code *ControllerTest} and for anything that genuinely exercises persistence.
 * Service tests do <em>not</em> belong here — business rules are tested with a mocked repository
 * so that the inner loop (`make quick`) needs no Docker and stays in the seconds.
 *
 * <p>The container is started once per JVM and shared by every test class. It is also marked
 * reusable, so with {@code testcontainers.reuse.enable=true} in {@code ~/.testcontainers.properties}
 * it survives between runs and successive suites skip the start-up cost entirely. Each test class
 * clears the tables it uses, so a surviving container never leaks state between runs.
 */
@SpringBootTest
public abstract class AbstractIntegrationTest {

    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>(DockerImageName.parse("postgres:16-alpine")).withReuse(true);

    static {
        POSTGRES.start();
    }

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }
}
