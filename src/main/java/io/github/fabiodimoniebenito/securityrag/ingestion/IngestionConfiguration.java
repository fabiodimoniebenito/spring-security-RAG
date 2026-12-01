package io.github.fabiodimoniebenito.securityrag.ingestion;

import io.github.fabiodimoniebenito.securityrag.ingestion.owasp.OwaspCheatSheetClient;
import io.github.fabiodimoniebenito.securityrag.ingestion.owasp.OwaspCheatSheetParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/**
 * Crea los objetos de la ingesta. Las clases de dominio (chunker, parser, servicio) no llevan
 * anotaciones de Spring: se configuran aquí, lo que las mantiene simples y fáciles de testear.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(IngestionProperties.class)
class IngestionConfiguration {

    private static final Logger log = LoggerFactory.getLogger(IngestionConfiguration.class);

    @Bean
    MarkdownChunker markdownChunker(IngestionProperties properties) {
        return new MarkdownChunker(properties.chunking().maxChars(), properties.chunking().overlapChars());
    }

    @Bean
    IngestionService ingestionService(DocumentRepository repository, MarkdownChunker chunker) {
        return new IngestionService(repository, chunker);
    }

    @Bean
    OwaspCheatSheetClient owaspCheatSheetClient(RestClient.Builder restClientBuilder, IngestionProperties properties) {
        IngestionProperties.Owasp owasp = properties.owasp();
        return new OwaspCheatSheetClient(
                restClientBuilder.build(),
                new OwaspCheatSheetParser(owasp.maxEntryBytes(), owasp.maxEntries()),
                owasp);
    }

    /**
     * Ejecuta la ingesta de OWASP al arrancar, solo si {@code app.ingestion.run-on-startup=true}.
     * Más adelante la convertiremos en una tarea programada.
     */
    @Bean
    @ConditionalOnBooleanProperty("app.ingestion.run-on-startup")
    ApplicationRunner owaspIngestionRunner(OwaspCheatSheetClient client, IngestionService service) {
        return args -> {
            log.info("Descargando OWASP Cheat Sheets...");
            service.ingest(client.fetchAll());
        };
    }
}
