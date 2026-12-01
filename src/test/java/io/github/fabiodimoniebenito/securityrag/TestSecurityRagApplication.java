package io.github.fabiodimoniebenito.securityrag;

import org.springframework.boot.SpringApplication;

/**
 * Alternativa a compose.yaml: arranca la app usando el Postgres de Testcontainers.
 * Útil para desarrollar sin mantener contenedores a mano. Ejecuta: ./mvnw spring-boot:test-run
 */
public class TestSecurityRagApplication {

    public static void main(String[] args) {
        SpringApplication.from(SecurityRagApplication::main)
                .with(TestcontainersConfiguration.class)
                .run(args);
    }
}
