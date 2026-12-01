package io.github.fabiodimoniebenito.securityrag.ingestion;

import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Acceso a las tablas document y chunk con SQL explícito (JdbcClient).
 * <p>
 * Usamos SQL en vez de JPA a propósito: en la fase 1 añadiremos operadores de pgvector
 * ({@code <=>}) que JPA no conoce, y así ves exactamente qué consulta llega a la base de datos.
 */
@Repository
public class DocumentRepository {

    private final JdbcClient jdbc;

    public DocumentRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<String> findContentHash(String source, String sourceId) {
        return jdbc.sql("SELECT content_hash FROM document WHERE source = :source AND source_id = :sourceId")
                .param("source", source)
                .param("sourceId", sourceId)
                .query(String.class)
                .optional();
    }

    /**
     * Guarda el documento y reemplaza todos sus fragmentos en una única transacción:
     * nunca quedará un documento a medias (con fragmentos viejos y nuevos mezclados).
     */
    @Transactional
    public void saveWithChunks(SourceDocument document, String contentHash, List<Chunk> chunks) {
        long documentId = jdbc.sql("""
                        INSERT INTO document (source, source_id, title, url, content_hash)
                        VALUES (:source, :sourceId, :title, :url, :hash)
                        ON CONFLICT (source, source_id) DO UPDATE
                           SET title = EXCLUDED.title,
                               url = EXCLUDED.url,
                               content_hash = EXCLUDED.content_hash,
                               ingested_at = now()
                        RETURNING id
                        """)
                .param("source", document.source())
                .param("sourceId", document.sourceId())
                .param("title", document.title())
                .param("url", document.url())
                .param("hash", contentHash)
                .query(Long.class)
                .single();

        jdbc.sql("DELETE FROM chunk WHERE document_id = :id").param("id", documentId).update();

        for (Chunk chunk : chunks) {
            jdbc.sql("""
                            INSERT INTO chunk (document_id, chunk_index, heading_path, content)
                            VALUES (:documentId, :index, :headingPath, :content)
                            """)
                    .param("documentId", documentId)
                    .param("index", chunk.index())
                    .param("headingPath", chunk.headingPath())
                    .param("content", chunk.content())
                    .update();
        }
    }

    public long countChunks(String source) {
        return jdbc.sql("""
                        SELECT count(*) FROM chunk c JOIN document d ON d.id = c.document_id
                        WHERE d.source = :source
                        """)
                .param("source", source)
                .query(Long.class)
                .single();
    }
}
