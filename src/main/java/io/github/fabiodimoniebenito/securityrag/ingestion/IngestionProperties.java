package io.github.fabiodimoniebenito.securityrag.ingestion;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Configuración tipada de la ingesta (prefijo {@code app.ingestion} en application.yaml).
 * <p>
 * Con {@code @Validated}, la aplicación NO arranca si un valor es inválido: mejor fallar al
 * desplegar que descubrir el error en mitad de una ingesta.
 */
@Validated
@ConfigurationProperties("app.ingestion")
public record IngestionProperties(
        boolean runOnStartup,
        @Valid @NotNull Chunking chunking,
        @Valid @NotNull Owasp owasp) {

    public record Chunking(@Min(200) int maxChars, @Min(0) int overlapChars) {
    }

    public record Owasp(
            @NotBlank String archiveUrl,
            @NotBlank String ref,
            @Min(1) long maxEntryBytes,
            @Min(1) int maxEntries) {
    }
}
