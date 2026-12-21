-- Empresa pasa a llamarse Cliente (estudio de decoración).
-- Solo se renombra: los datos se conservan.

ALTER TABLE empresas RENAME TO clientes;
ALTER TABLE clientes RENAME CONSTRAINT empresas_pkey TO clientes_pkey;
ALTER SEQUENCE empresas_id_seq RENAME TO clientes_id_seq;
