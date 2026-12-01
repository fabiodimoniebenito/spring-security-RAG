package io.github.fabiodimoniebenito.securityrag.ingestion;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Orquesta la ingesta: documento → hash → trocear → guardar.
 * <p>
 * Es <b>idempotente</b>: ejecutarla dos veces con los mismos documentos no cambia nada.
 * Gracias al hash SHA-256 solo se reprocesan los documentos que han cambiado, lo que
 * importará mucho cuando cada fragmento cueste una llamada a la API de embeddings.
 */
public class IngestionService {

    private static final Logger log = LoggerFactory.getLogger(IngestionService.class);

    private final DocumentRepository repository;
    private final MarkdownChunker chunker;

    public IngestionService(DocumentRepository repository, MarkdownChunker chunker) {
        this.repository = repository;
        this.chunker = chunker;
    }

    public IngestionReport ingest(List<SourceDocument> documents) {
        int created = 0;
        int updated = 0;
        int unchanged = 0;
        int chunkCount = 0;

        for (SourceDocument document : documents) {
            String hash = sha256(document.content());
            Optional<String> storedHash = repository.findContentHash(document.source(), document.sourceId());

            if (storedHash.filter(hash::equals).isPresent()) {
                unchanged++;
                continue;
            }
            List<Chunk> chunks = chunker.chunk(document.content());
            repository.saveWithChunks(document, hash, chunks);
            chunkCount += chunks.size();
            if (storedHash.isPresent()) {
                updated++;
            } else {
                created++;
            }
        }

        IngestionReport report = new IngestionReport(created, updated, unchanged, chunkCount);
        log.info("Ingesta terminada: {} nuevos, {} actualizados, {} sin cambios, {} fragmentos escritos",
                report.created(), report.updated(), report.unchanged(), report.chunks());
        return report;
    }

    static String sha256(String content) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(content.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 siempre está disponible en la JVM", e);
        }
    }
}
