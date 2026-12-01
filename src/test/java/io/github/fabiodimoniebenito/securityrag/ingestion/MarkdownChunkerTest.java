package io.github.fabiodimoniebenito.securityrag.ingestion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.List;
import org.junit.jupiter.api.Test;

class MarkdownChunkerTest {

    private final MarkdownChunker chunker = new MarkdownChunker(200, 60);

    @Test
    void cortaPorTitulosYGuardaLaRutaDeTitulos() {
        String md = """
                # CSRF Cheat Sheet

                Introducción.

                ## Token Based Mitigation

                Usa tokens.

                ### Synchronizer Token Pattern

                Un token por sesión.

                ## SameSite Cookie

                Usa SameSite.
                """;

        List<Chunk> chunks = chunker.chunk(md);

        assertThat(chunks).extracting(Chunk::headingPath).containsExactly(
                "CSRF Cheat Sheet",
                "CSRF Cheat Sheet > Token Based Mitigation",
                "CSRF Cheat Sheet > Token Based Mitigation > Synchronizer Token Pattern",
                "CSRF Cheat Sheet > SameSite Cookie");
        assertThat(chunks).extracting(Chunk::content)
                .containsExactly("Introducción.", "Usa tokens.", "Un token por sesión.", "Usa SameSite.");
        assertThat(chunks).extracting(Chunk::index).containsExactly(0, 1, 2, 3);
    }

    @Test
    void ignoraTitulosSinContenido() {
        List<Chunk> chunks = chunker.chunk("# Título\n\n## Sección\n\nTexto.\n");

        assertThat(chunks).singleElement()
                .extracting(Chunk::headingPath).isEqualTo("Título > Sección");
    }

    @Test
    void noTrataComoTituloUnComentarioDentroDeUnBloqueDeCodigo() {
        String md = """
                # Título

                ```bash
                # esto es un comentario, no un título
                echo hola
                ```
                """;

        List<Chunk> chunks = chunker.chunk(md);

        assertThat(chunks).singleElement().satisfies(chunk -> {
            assertThat(chunk.headingPath()).isEqualTo("Título");
            assertThat(chunk.content()).contains("# esto es un comentario");
        });
    }

    @Test
    void divideSeccionesLargasPorParrafosConSolapamiento() {
        String p1 = "a".repeat(120);
        String p2 = "b".repeat(50);  // corto: cabe como solapamiento
        String p3 = "c".repeat(120);
        String md = "# T\n\n" + p1 + "\n\n" + p2 + "\n\n" + p3 + "\n";

        List<Chunk> chunks = chunker.chunk(md);

        assertThat(chunks).extracting(Chunk::content).containsExactly(
                p1 + "\n\n" + p2,
                p2 + "\n\n" + p3); // p2 se repite: es el solapamiento
        assertThat(chunks).allSatisfy(c -> assertThat(c.content().length()).isLessThanOrEqualTo(200));
    }

    @Test
    void noPartePorLaMitadUnBloqueDeCodigoConLineasEnBlanco() {
        String code = "```java\nclass A {}\n\nclass B {}\n```";
        List<Chunk> chunks = chunker.chunk("# T\n\n" + "x".repeat(150) + "\n\n" + code + "\n");

        assertThat(chunks).anySatisfy(c -> assertThat(c.content()).contains(code));
    }

    @Test
    void cortaParrafosEnormesPorEspacios() {
        String palabras = "palabra ".repeat(100).strip(); // ~800 caracteres sin líneas en blanco

        List<Chunk> chunks = chunker.chunk("# T\n\n" + palabras);

        assertThat(chunks).hasSizeGreaterThan(1)
                .allSatisfy(c -> {
                    assertThat(c.content().length()).isLessThanOrEqualTo(200);
                    assertThat(c.content()).doesNotStartWith(" ").doesNotEndWith(" ");
                });
    }

    @Test
    void rechazaConfiguracionInvalida() {
        assertThatIllegalArgumentException().isThrownBy(() -> new MarkdownChunker(100, 100));
        assertThatIllegalArgumentException().isThrownBy(() -> new MarkdownChunker(0, 0));
    }
}
