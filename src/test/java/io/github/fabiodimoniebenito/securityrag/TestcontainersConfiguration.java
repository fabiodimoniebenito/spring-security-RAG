package io.github.fabiodimoniebenito.securityrag;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Levanta un PostgreSQL real con pgvector en Docker para los tests.
 * <p>
 * {@code @ServiceConnection} hace que Spring Boot configure el DataSource apuntando al contenedor,
 * sin escribir URL ni credenciales. Así los tests prueban contra la misma base de datos que producción,
 * no contra H2 u otra BD en memoria que se comporta distinto.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    static final DockerImageName PGVECTOR_IMAGE =
            DockerImageName.parse("pgvector/pgvector:0.8.1-pg18").asCompatibleSubstituteFor("postgres");

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        return new PostgreSQLContainer(PGVECTOR_IMAGE);
    }
}
