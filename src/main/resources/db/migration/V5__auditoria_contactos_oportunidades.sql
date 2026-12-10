-- AUDITORÍA: quién creó cada fila, quién la modificó por última vez y cuándo.
-- Las filas que ya existían quedan con estos campos vacíos (no se sabe quién las creó)
ALTER TABLE contacto
    ADD COLUMN creado_por    VARCHAR(255),
    ADD COLUMN creado_en     TIMESTAMP(6) WITH TIME ZONE,
    ADD COLUMN modificado_por VARCHAR(255),
    ADD COLUMN modificado_en TIMESTAMP(6) WITH TIME ZONE;

ALTER TABLE oportunidad
    ADD COLUMN creado_por    VARCHAR(255),
    ADD COLUMN creado_en     TIMESTAMP(6) WITH TIME ZONE,
    ADD COLUMN modificado_por VARCHAR(255),
    ADD COLUMN modificado_en TIMESTAMP(6) WITH TIME ZONE;
