package io.github.fabiodimoniebenito.securityrag.ingestion;

/**
 * Fragmento de un documento: la unidad que se indexa, se recupera y se cita.
 *
 * @param index       posición dentro del documento (0, 1, 2...)
 * @param headingPath ruta de títulos, p. ej. "CSRF Prevention Cheat Sheet > Token Based Mitigation"
 * @param content     texto del fragmento
 */
public record Chunk(int index, String headingPath, String content) {
}
