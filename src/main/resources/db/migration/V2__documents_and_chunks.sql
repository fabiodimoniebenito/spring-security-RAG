-- Un "document" es una fuente completa (p. ej. una OWASP Cheat Sheet).
-- Un "chunk" es un fragmento de ese documento: la unidad que se recupera y se cita.
CREATE TABLE document (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    source       TEXT        NOT NULL,              -- origen: 'owasp-cheatsheets', 'spring-security-docs'...
    source_id    TEXT        NOT NULL,              -- identificador estable dentro del origen (nombre de fichero)
    title        TEXT        NOT NULL,
    url          TEXT        NOT NULL,              -- enlace público para citar la fuente
    content_hash CHAR(64)    NOT NULL,              -- SHA-256 del contenido: si no cambia, no se reprocesa
    ingested_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uk_document_source UNIQUE (source, source_id)
);

CREATE TABLE chunk (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    document_id  BIGINT  NOT NULL REFERENCES document (id) ON DELETE CASCADE,
    chunk_index  INT     NOT NULL,                  -- posición dentro del documento
    heading_path TEXT    NOT NULL,                  -- "Título > Sección > Subsección", para citar y dar contexto
    content      TEXT    NOT NULL,
    CONSTRAINT uk_chunk_position UNIQUE (document_id, chunk_index)
);

-- La columna de embeddings se añadirá en una migración posterior:
-- su dimensión (768, 1024, 1536...) depende del modelo de embeddings que elijamos.
