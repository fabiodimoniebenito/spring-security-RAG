# 0002. Monolito modular en lugar de microservicios

- **Estado:** aceptada
- **Fecha:** 2026-12-01

## Contexto

El sistema tiene dos flujos (ingesta de documentos y consulta) y un análisis de dependencias. Podrían ser servicios separados, pero lo desarrolla una persona y debe desplegarse de forma barata.

## Decisión

Una sola aplicación Spring Boot con paquetes separados por responsabilidad (`ingestion`, `retrieval`, `chat`, `dependencies`, `api`). Los paquetes se comunican por interfaces públicas, no accediendo a las clases internas de otros.

## Consecuencias

- Un único despliegue, una base de datos, un pipeline de CI: menos coste y menos complejidad operativa.
- Si en el futuro la ingesta necesitara escalar aparte, los límites ya están marcados y se podría extraer.
- Evaluaremos Spring Modulith para verificar esos límites automáticamente con tests.
