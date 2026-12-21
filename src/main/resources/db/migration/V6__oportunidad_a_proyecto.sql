-- Oportunidad pasa a llamarse Proyecto (estudio de decoración).
-- Solo se renombra: los datos se conservan.

ALTER TABLE oportunidad RENAME TO proyecto;
ALTER TABLE proyecto RENAME COLUMN importe TO presupuesto;
ALTER TABLE proyecto RENAME COLUMN fecha_cierre_prevista TO fecha_entrega;

-- nombres internos de PostgreSQL, para que no quede rastro de "oportunidad"
ALTER TABLE proyecto RENAME CONSTRAINT oportunidad_pkey TO proyecto_pkey;
ALTER TABLE proyecto RENAME CONSTRAINT fk_oportunidad_contacto TO fk_proyecto_contacto;
ALTER SEQUENCE oportunidad_id_seq RENAME TO proyecto_id_seq;

-- fases de venta → fases de decoración
ALTER TABLE proyecto DROP CONSTRAINT oportunidad_fase_check;

UPDATE proyecto SET fase = CASE fase
    WHEN 'PROSPECCION'   THEN 'IDEA'
    WHEN 'CUALIFICACION' THEN 'IDEA'
    WHEN 'PROPUESTA'     THEN 'DISENO'
    WHEN 'NEGOCIACION'   THEN 'DISENO'
    WHEN 'GANADA'        THEN 'ENTREGADO'
    WHEN 'PERDIDA'       THEN 'CANCELADO'
    ELSE fase
END;

ALTER TABLE proyecto ADD CONSTRAINT proyecto_fase_check
    CHECK (fase IN ('IDEA', 'DISENO', 'COMPRAS', 'OBRA', 'ENTREGADO', 'CANCELADO'));
