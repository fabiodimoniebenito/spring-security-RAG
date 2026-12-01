-- Activa la extensión pgvector: añade el tipo "vector" y los operadores de distancia
-- (<-> euclídea, <=> coseno, <#> producto interno) que usaremos para la búsqueda semántica.
CREATE EXTENSION IF NOT EXISTS vector;
