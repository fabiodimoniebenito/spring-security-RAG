package io.github.fabiodimoniebenito.securityrag.ingestion;

/**
 * Documento de origen ya descargado, antes de trocearlo.
 *
 * @param source   origen del documento, p. ej. {@code owasp-cheatsheets}
 * @param sourceId identificador estable dentro del origen
 * @param title    título legible
 * @param url      enlace público para citarlo
 * @param content  contenido en Markdown
 */
public record SourceDocument(String source, String sourceId, String title, String url, String content) {
}
