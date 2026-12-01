package io.github.fabiodimoniebenito.securityrag.ingestion;

/** Resumen de una ejecución de ingesta. */
public record IngestionReport(int created, int updated, int unchanged, int chunks) {
}
