-- AUDITORÍA: quién creó cada fila, quién la modificó por última vez y cuándo.
-- Las filas que ya existían quedan con estos campos vacíos (no se sabe quién las creó)
ALTER TABLE actividades
    ADD COLUMN creado_por    VARCHAR(255),
    ADD COLUMN creado_en     TIMESTAMP(6) WITH TIME ZONE,
    ADD COLUMN modificado_por VARCHAR(255),
    ADD COLUMN modificado_en TIMESTAMP(6) WITH TIME ZONE;
