package io.github.fabiodimoniebenito.securityrag.ingestion.owasp;

import io.github.fabiodimoniebenito.securityrag.ingestion.IngestionProperties;
import io.github.fabiodimoniebenito.securityrag.ingestion.SourceDocument;
import java.util.List;
import org.springframework.web.client.RestClient;

/**
 * Descarga el repositorio de OWASP Cheat Sheets como zip, fijado a un commit concreto.
 * <p>
 * Fijar el commit (y no "master") hace la ingesta reproducible: dos ejecuciones indexan exactamente
 * el mismo contenido, y actualizarlo es un cambio explícito y revisable en la configuración.
 */
public class OwaspCheatSheetClient {

    private final RestClient restClient;
    private final OwaspCheatSheetParser parser;
    private final IngestionProperties.Owasp properties;

    public OwaspCheatSheetClient(RestClient restClient, OwaspCheatSheetParser parser,
                                 IngestionProperties.Owasp properties) {
        this.restClient = restClient;
        this.parser = parser;
        this.properties = properties;
    }

    public List<SourceDocument> fetchAll() {
        return restClient.get()
                .uri(properties.archiveUrl(), properties.ref())
                .exchange((request, response) -> {
                    if (!response.getStatusCode().is2xxSuccessful()) {
                        throw new IllegalStateException("Descarga de OWASP fallida: HTTP " + response.getStatusCode());
                    }
                    // Procesamos el zip en streaming, sin cargarlo entero en memoria.
                    return parser.parse(response.getBody());
                });
    }
}
