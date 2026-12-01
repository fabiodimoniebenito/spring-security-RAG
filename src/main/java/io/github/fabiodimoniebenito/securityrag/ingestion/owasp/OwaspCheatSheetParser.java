package io.github.fabiodimoniebenito.securityrag.ingestion.owasp;

import io.github.fabiodimoniebenito.securityrag.ingestion.SourceDocument;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Extrae las cheat sheets del zip del repositorio OWASP/CheatSheetSeries.
 * <p>
 * Seguridad: un zip descargado es entrada no confiable. No escribimos nada en disco (así evitamos
 * "zip slip", rutas como {@code ../../etc/passwd}) y limitamos tamaño por fichero y número de ficheros
 * para protegernos de una "zip bomb" (un zip pequeño que descomprimido ocupa gigas).
 */
public class OwaspCheatSheetParser {

    public static final String SOURCE = "owasp-cheatsheets";
    private static final String PUBLIC_URL = "https://cheatsheetseries.owasp.org/cheatsheets/%s.html";

    // "<carpeta-raíz>/cheatsheets/Nombre_Cheat_Sheet.md", sin subcarpetas
    private static final Pattern CHEAT_SHEET_ENTRY = Pattern.compile("^[^/]+/cheatsheets/([^/]+)\\.md$");
    private static final Pattern TITLE = Pattern.compile("(?m)^#\\s+(.+?)\\s*$");

    private final long maxEntryBytes;
    private final int maxEntries;

    public OwaspCheatSheetParser(long maxEntryBytes, int maxEntries) {
        this.maxEntryBytes = maxEntryBytes;
        this.maxEntries = maxEntries;
    }

    public List<SourceDocument> parse(InputStream zip) {
        List<SourceDocument> documents = new ArrayList<>();
        int entries = 0;
        try (ZipInputStream in = new ZipInputStream(zip, StandardCharsets.UTF_8)) {
            ZipEntry entry;
            while ((entry = in.getNextEntry()) != null) {
                if (++entries > maxEntries) {
                    throw new IllegalStateException("El zip tiene más de " + maxEntries + " entradas");
                }
                Matcher name = CHEAT_SHEET_ENTRY.matcher(entry.getName());
                if (entry.isDirectory() || !name.matches()) {
                    continue;
                }
                String fileName = name.group(1);
                String content = readLimited(in, entry.getName());
                documents.add(new SourceDocument(
                        SOURCE, fileName, titleOf(content, fileName), PUBLIC_URL.formatted(fileName), content));
            }
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer el zip de OWASP Cheat Sheets", e);
        }
        return documents;
    }

    /** Lee como máximo maxEntryBytes; no nos fiamos del tamaño que declara la cabecera del zip. */
    private String readLimited(InputStream in, String entryName) throws IOException {
        byte[] bytes = in.readNBytes((int) Math.min(Integer.MAX_VALUE - 8, maxEntryBytes + 1));
        if (bytes.length > maxEntryBytes) {
            throw new IllegalStateException("Fichero demasiado grande en el zip: " + entryName);
        }
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private static String titleOf(String content, String fileName) {
        Matcher title = TITLE.matcher(content);
        return title.find() ? title.group(1) : fileName.replace('_', ' ');
    }
}
