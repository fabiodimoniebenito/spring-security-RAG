# 0003. PostgreSQL + pgvector como almacén vectorial

- **Estado:** aceptada
- **Fecha:** 2026-12-01

## Contexto

Un RAG necesita guardar *embeddings* (vectores) y buscar los más parecidos a la pregunta. Opciones: bases de datos vectoriales dedicadas (Pinecone, Qdrant, Weaviate) o una extensión de una base de datos relacional.

## Decisión

PostgreSQL con la extensión **pgvector**.

## Consecuencias

- Una única base de datos para vectores, metadatos, texto (full‑text search para búsqueda híbrida) y datos de la aplicación, con transacciones y SQL de siempre.
- Disponible como servicio gestionado en AWS RDS, Azure, Neon o Supabase.
- Spring AI la soporta de forma nativa (`PgVectorStore`).
- Para muchos millones de vectores una base de datos dedicada podría rendir mejor; no es el caso de este proyecto.
