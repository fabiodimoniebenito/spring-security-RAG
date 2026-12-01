package io.github.fabiodimoniebenito.securityrag;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/**
 * Test de integración: arranca la aplicación completa contra un Postgres real (Testcontainers).
 * Se ejecuta con "mvn verify" (failsafe) porque necesita Docker y tarda más que un test unitario.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SecurityRagApplicationIT {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private MockMvcTester mvc;

    @Test
    void flywayActivaLaExtensionPgvector() {
        Integer extensions = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM pg_extension WHERE extname = 'vector'", Integer.class);

        assertThat(extensions).isEqualTo(1);
    }

    @Test
    void pgvectorCalculaLaDistanciaCoseno() {
        // Dos vectores ortogonales tienen distancia coseno 1; idénticos, 0.
        Double distancia = jdbcTemplate.queryForObject(
                "SELECT '[1,0,0]'::vector <=> '[0,1,0]'::vector", Double.class);

        assertThat(distancia).isEqualTo(1.0);
    }

    @Test
    void healthEstaUp() {
        assertThat(mvc.get().uri("/actuator/health"))
                .hasStatusOk()
                .bodyJson().extractingPath("$.status").isEqualTo("UP");
    }

    @Test
    void endpointsSensiblesDeActuatorNoEstanExpuestos() {
        assertThat(mvc.get().uri("/actuator/env")).hasStatus(404);
        assertThat(mvc.get().uri("/actuator/heapdump")).hasStatus(404);
    }
}
