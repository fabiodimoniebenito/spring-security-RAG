package io.github.fabiodimoniebenito.securityrag.ingestion.owasp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import io.github.fabiodimoniebenito.securityrag.ingestion.SourceDocument;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;

class OwaspCheatSheetParserTest {

    private final OwaspCheatSheetParser parser = new OwaspCheatSheetParser(1024, 100);

    @Test
    void extraeSoloLasCheatSheetsConTituloYUrlPublica() throws IOException {
        Map<String, String> files = new LinkedHashMap<>();
        files.put("CheatSheetSeries-abc/README.md", "# No soy una cheat sheet");
        files.put("CheatSheetSeries-abc/cheatsheets/Session_Management_Cheat_Sheet.md",
                "# Session Management Cheat Sheet\n\n## Intro\n\nTexto.");
        files.put("CheatSheetSeries-abc/cheatsheets/assets/imagen.md", "ignorada: subcarpeta");
        files.put("CheatSheetSeries-abc/cheatsheets/Sin_Titulo.md", "Sin título de nivel 1.");

        List<SourceDocument> docs = parser.parse(zip(files));

        assertThat(docs).hasSize(2);
        assertThat(docs.getFirst()).satisfies(doc -> {
            assertThat(doc.source()).isEqualTo("owasp-cheatsheets");
            assertThat(doc.sourceId()).isEqualTo("Session_Management_Cheat_Sheet");
            assertThat(doc.title()).isEqualTo("Session Management Cheat Sheet");
            assertThat(doc.url())
                    .isEqualTo("https://cheatsheetseries.owasp.org/cheatsheets/Session_Management_Cheat_Sheet.html");
        });
        assertThat(docs.get(1).title()).isEqualTo("Sin Titulo");
    }

    @Test
    void rechazaFicherosDemasiadoGrandes() throws IOException {
        var zip = zip(Map.of("root/cheatsheets/Grande.md", "x".repeat(2000)));

        assertThatIllegalStateException().isThrownBy(() -> parser.parse(zip))
                .withMessageContaining("demasiado grande");
    }

    @Test
    void rechazaZipsConDemasiadasEntradas() throws IOException {
        Map<String, String> files = new LinkedHashMap<>();
        for (int i = 0; i < 101; i++) {
            files.put("root/otros/f" + i + ".txt", "");
        }
        var zip = zip(files);

        assertThatIllegalStateException().isThrownBy(() -> parser.parse(zip))
                .withMessageContaining("entradas");
    }

    private static ByteArrayInputStream zip(Map<String, String> files) throws IOException {
        var bytes = new ByteArrayOutputStream();
        try (var out = new ZipOutputStream(bytes)) {
            for (var file : files.entrySet()) {
                out.putNextEntry(new ZipEntry(file.getKey()));
                out.write(file.getValue().getBytes(StandardCharsets.UTF_8));
                out.closeEntry();
            }
        }
        return new ByteArrayInputStream(bytes.toByteArray());
    }
}
