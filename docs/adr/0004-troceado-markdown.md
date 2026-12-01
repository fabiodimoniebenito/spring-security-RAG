# 0004. Troceado de Markdown por estructura, con límite de tamaño y solapamiento

- **Estado:** aceptada
- **Fecha:** 2026-12-01

## Contexto

Para recuperar información relevante hay que dividir cada documento en fragmentos (*chunks*). Opciones habituales:

| Estrategia | Ventaja | Problema |
|---|---|---|
| Tamaño fijo (N caracteres/tokens) | Trivial | Corta frases, secciones y código por la mitad |
| Por frases o párrafos | Respeta frases | Pierde a qué sección pertenece cada párrafo |
| **Por estructura (títulos)** | Cada fragmento trata una sola idea | Hay secciones muy largas o muy cortas |
| Semántica (embeddings) | Corta donde cambia el tema | Lenta, cara y difícil de depurar |

Las OWASP Cheat Sheets son Markdown bien estructurado: cada sección `##`/`###` trata un tema concreto.

## Decisión

1. Cortar por títulos de nivel 1 a 3 y guardar la **ruta de títulos** (`CSRF Cheat Sheet > Token-Based Mitigation`) junto al fragmento.
2. Si una sección supera **2000 caracteres** (~500 tokens), dividirla por párrafos, con **solapamiento** de un párrafo (máx. 300 caracteres) entre fragmentos consecutivos.
3. No cortar nunca dentro de un bloque de código.
4. Valores configurables en `app.ingestion.chunking`.

## Consecuencias

- Ingesta real (OWASP, commit `5abf24e`): 143 documentos → 2978 fragmentos; media 879 caracteres, mediana 723, máximo 2000.
- 65 fragmentos tienen menos de 100 caracteres (secciones casi vacías). En la fase 2 mediremos si conviene fusionarlos con el siguiente.
- La ruta de títulos se usará para citar la fuente y como contexto adicional al calcular el embedding.
- Los parámetros (2000/300) son un punto de partida razonable, no un óptimo: se ajustarán con el set de evaluación de la fase 2.
