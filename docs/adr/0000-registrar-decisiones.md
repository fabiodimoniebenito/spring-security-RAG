# 0000. Registrar las decisiones de arquitectura

- **Estado:** aceptada
- **Fecha:** 2026-12-01

## Contexto

En un proyecto que dura meses se olvida *por qué* se tomó cada decisión. Quien llega después (o tú mismo en seis meses) solo ve el *qué* en el código.

## Decisión

Usaremos ADRs (Architecture Decision Records): ficheros Markdown cortos en `docs/adr/`, numerados, con **contexto, decisión y consecuencias**. Un ADR no se edita para cambiar de opinión: se crea uno nuevo que lo sustituye.

## Consecuencias

- El historial de decisiones queda versionado junto al código y se revisa en los PRs.
- Coste pequeño: unos minutos por decisión relevante (no por cada detalle).
