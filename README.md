# spring-security-rag

Asistente de seguridad para aplicaciones **Spring Boot** basado en **RAG** (Retrieval-Augmented Generation).

- Responde dudas de seguridad ("¿cómo configuro CSRF y CORS en Spring Security?") citando las fuentes: **OWASP Cheat Sheets** y la documentación oficial de **Spring Security**.
- Analiza tu `pom.xml` y la versión de tu JDK para detectar **dependencias con vulnerabilidades conocidas** (OSV / GitHub Advisories) y explica cómo mitigarlas.

> 🚧 Proyecto en desarrollo activo. Ver el [roadmap](#roadmap).

## Stack

| Capa | Tecnología |
|---|---|
| Lenguaje | Java 25 (LTS), mínimo 25.0.5.1 |
| Framework | Spring Boot 4.2, Spring AI 2.1 |
| Base de datos | PostgreSQL 18 + pgvector |
| Migraciones | Flyway |
| Tests | JUnit 5, AssertJ, Testcontainers |
| CI | GitHub Actions + Dependabot |
| Despliegue (previsto) | Docker, AWS (ECS / RDS) con Terraform |

## Arquitectura

```
                ┌──────────── Ingesta (job) ────────────┐
 OWASP / Docs → │ extraer texto → trocear → embeddings  │ → PostgreSQL + pgvector
                └───────────────────────────────────────┘          │
                                                                   ▼
 Pregunta → API REST → búsqueda híbrida (vector + texto) → reranking → LLM → respuesta con citas

 pom.xml → API REST → consulta determinista a OSV → informe de vulnerabilidades (+ explicación con RAG)
```

Monolito modular: un único despliegue, con paquetes separados por responsabilidad. Ver [ADR 0002](docs/adr/0002-monolito-modular.md).

## Ejecutar en local

Requisitos: **JDK 25.0.5.1+** y **Docker**.

```bash
./mvnw spring-boot:run      # arranca la app y, automáticamente, el Postgres de compose.yaml
curl localhost:8080/actuator/health
```

Alternativa sin compose (usa Testcontainers):

```bash
./mvnw spring-boot:test-run
```

## Ingesta de documentos

```bash
./mvnw spring-boot:run -Dspring-boot.run.arguments=--app.ingestion.run-on-startup=true
```

Descarga las OWASP Cheat Sheets (commit fijado en `application.yaml`), las trocea y las guarda en Postgres. Es idempotente: si la ejecutas otra vez, solo reprocesa los documentos que hayan cambiado.

## Tests

```bash
./mvnw test     # tests unitarios (*Test)
./mvnw verify   # + tests de integración (*IT) contra Postgres real en Docker
```

## Decisiones de arquitectura

Las decisiones importantes se documentan como ADR (Architecture Decision Records) en [`docs/adr`](docs/adr).

## Roadmap

- [x] **Fase 0 — Base:** Spring Boot, Postgres + pgvector, Flyway, Testcontainers, Docker, CI.
- [ ] **Fase 1 — RAG de punta a punta:**
  - [x] Ingesta de OWASP Cheat Sheets: descarga, troceado por estructura y almacenamiento idempotente.
  - [ ] Embeddings y búsqueda vectorial (primero con SQL a mano, luego con Spring AI).
  - [ ] Respuestas con citas.
- [ ] **Fase 2 — Calidad:** set de evaluación, búsqueda híbrida, filtros por metadatos, reranking.
- [ ] **Fase 3 — Análisis de dependencias:** subir `pom.xml`, consultar OSV, detectar JDK vulnerable, explicar mitigaciones.
- [ ] **Fase 4 — Producto:** interfaz web, streaming, Spring Security, límites de uso.
- [ ] **Fase 5 — Producción:** AWS con Terraform, observabilidad, coste por consulta.

## Licencias de los datos

Las [OWASP Cheat Sheets](https://cheatsheetseries.owasp.org/) se publican bajo [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). El asistente cita y enlaza siempre la cheat sheet de la que procede cada respuesta.

## Seguridad

Ningún secreto se guarda en el repositorio: la configuración sensible llega por variables de entorno (ver [`.env.example`](.env.example)).
