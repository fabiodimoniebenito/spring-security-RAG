package io.github.fabiodimoniebenito.securityrag.ingestion;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.fabiodimoniebenito.securityrag.TestcontainersConfiguration;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class IngestionServiceIT {

    private static final String SOURCE = "test-source";

    @Autowired
    private IngestionService service;

    @Autowired
    private DocumentRepository repository;

    @Autowired
    private JdbcClient jdbc;

    @BeforeEach
    void limpiar() {
        jdbc.sql("DELETE FROM document WHERE source = :s").param("s", SOURCE).update();
    }

    @Test
    void guardaDocumentosYFragmentos() {
        IngestionReport report = service.ingest(List.of(doc("csrf", "# CSRF\n\n## A\n\nUno.\n\n## B\n\nDos.")));

        assertThat(report).isEqualTo(new IngestionReport(1, 0, 0, 2));
        assertThat(repository.countChunks(SOURCE)).isEqualTo(2);
    }

    @Test
    void esIdempotenteYSoloReprocesaLoQueCambia() {
        service.ingest(List.of(doc("csrf", "# CSRF\n\nUno."), doc("xss", "# XSS\n\nDos.")));

        IngestionReport segunda = service.ingest(List.of(
                doc("csrf", "# CSRF\n\nUno."),                    // igual
                doc("xss", "# XSS\n\n## Nuevo\n\nDos.\n\n## Otro\n\nTres."))); // cambiado

        assertThat(segunda).isEqualTo(new IngestionReport(0, 1, 1, 2));
        assertThat(repository.countChunks(SOURCE)).isEqualTo(3); // 1 de csrf + 2 nuevos de xss, sin restos
    }

    private static SourceDocument doc(String id, String content) {
        return new SourceDocument(SOURCE, id, id.toUpperCase(), "https://example.org/" + id, content);
    }
}
