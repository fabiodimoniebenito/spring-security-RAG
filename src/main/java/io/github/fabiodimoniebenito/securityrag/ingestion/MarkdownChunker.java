package io.github.fabiodimoniebenito.securityrag.ingestion;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Trocea Markdown respetando su estructura.
 * <p>
 * Estrategia (ver docs/adr/0004-troceado-markdown.md):
 * <ol>
 *   <li>Corta por títulos {@code #}, {@code ##} y {@code ###}: cada sección habla de una sola idea,
 *       así que es la frontera natural de un fragmento.</li>
 *   <li>Si una sección supera {@code maxChars}, la divide por párrafos, repitiendo el último párrafo
 *       al principio del siguiente fragmento (solapamiento) para no perder contexto en el corte.</li>
 *   <li>Nunca corta dentro de un bloque de código: un ejemplo de código partido por la mitad no sirve.</li>
 * </ol>
 * Es una clase sin estado y sin dependencias de Spring: se prueba con tests unitarios puros.
 */
public class MarkdownChunker {

    private static final Pattern HEADING = Pattern.compile("^(#{1,3})\\s+(.+?)\\s*#*\\s*$");
    private static final String PATH_SEPARATOR = " > ";

    private final int maxChars;
    private final int overlapChars;

    public MarkdownChunker(int maxChars, int overlapChars) {
        if (maxChars <= 0 || overlapChars < 0 || overlapChars >= maxChars) {
            throw new IllegalArgumentException("Se necesita maxChars > 0 y 0 <= overlapChars < maxChars");
        }
        this.maxChars = maxChars;
        this.overlapChars = overlapChars;
    }

    public List<Chunk> chunk(String markdown) {
        List<Chunk> chunks = new ArrayList<>();
        for (Section section : splitIntoSections(markdown)) {
            for (String piece : splitBySize(section.body())) {
                chunks.add(new Chunk(chunks.size(), section.headingPath(), piece));
            }
        }
        return chunks;
    }

    // ---------- Paso 1: secciones por títulos ----------

    private record Section(String headingPath, String body) {
    }

    private List<Section> splitIntoSections(String markdown) {
        List<Section> sections = new ArrayList<>();
        String[] headings = new String[3]; // títulos activos de nivel 1, 2 y 3
        StringBuilder body = new StringBuilder();
        boolean inCodeBlock = false;

        for (String line : markdown.split("\\R", -1)) {
            if (isFence(line)) {
                inCodeBlock = !inCodeBlock;
            }
            Matcher heading = inCodeBlock ? null : HEADING.matcher(line);
            if (heading != null && heading.matches()) {
                addSection(sections, headings, body);
                int level = heading.group(1).length();
                headings[level - 1] = heading.group(2).trim();
                for (int i = level; i < headings.length; i++) {
                    headings[i] = null; // un "##" nuevo cierra el "###" anterior
                }
                body.setLength(0);
            } else {
                body.append(line).append('\n');
            }
        }
        addSection(sections, headings, body);
        return sections;
    }

    private static void addSection(List<Section> sections, String[] headings, StringBuilder body) {
        String text = body.toString().strip();
        if (text.isEmpty()) {
            return; // título sin contenido (p. ej. justo antes de un subtítulo)
        }
        List<String> path = new ArrayList<>();
        for (String h : headings) {
            if (h != null) {
                path.add(h);
            }
        }
        sections.add(new Section(String.join(PATH_SEPARATOR, path), text));
    }

    // ---------- Paso 2: secciones largas por párrafos, con solapamiento ----------

    private List<String> splitBySize(String text) {
        if (text.length() <= maxChars) {
            return List.of(text);
        }
        List<String> pieces = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        String previousParagraph = null;

        for (String paragraph : splitParagraphs(text)) {
            for (String part : hardSplit(paragraph)) {
                if (!current.isEmpty() && current.length() + 2 + part.length() > maxChars) {
                    pieces.add(current.toString());
                    current.setLength(0);
                    boolean overlapFits = previousParagraph != null
                            && previousParagraph.length() <= overlapChars
                            && previousParagraph.length() + 2 + part.length() <= maxChars;
                    if (overlapFits) {
                        current.append(previousParagraph);
                    }
                }
                if (!current.isEmpty()) {
                    current.append("\n\n");
                }
                current.append(part);
                previousParagraph = part;
            }
        }
        if (!current.isEmpty()) {
            pieces.add(current.toString());
        }
        return pieces;
    }

    /** Párrafos separados por líneas en blanco, sin romper bloques de código. */
    private static List<String> splitParagraphs(String text) {
        List<String> paragraphs = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inCodeBlock = false;
        for (String line : text.split("\\R", -1)) {
            if (isFence(line)) {
                inCodeBlock = !inCodeBlock;
            }
            if (line.isBlank() && !inCodeBlock) {
                if (!current.isEmpty()) {
                    paragraphs.add(current.toString().strip());
                    current.setLength(0);
                }
            } else {
                if (!current.isEmpty()) {
                    current.append('\n');
                }
                current.append(line);
            }
        }
        if (!current.isEmpty()) {
            paragraphs.add(current.toString().strip());
        }
        return paragraphs;
    }

    /** Último recurso: un párrafo más largo que maxChars se corta por el último espacio disponible. */
    private List<String> hardSplit(String paragraph) {
        List<String> parts = new ArrayList<>();
        String rest = paragraph;
        while (rest.length() > maxChars) {
            int cut = rest.lastIndexOf(' ', maxChars);
            if (cut <= 0) {
                cut = maxChars;
            }
            parts.add(rest.substring(0, cut).strip());
            rest = rest.substring(cut).strip();
        }
        if (!rest.isEmpty()) {
            parts.add(rest);
        }
        return parts;
    }

    private static boolean isFence(String line) {
        String trimmed = line.stripLeading();
        return trimmed.startsWith("```") || trimmed.startsWith("~~~");
    }
}
