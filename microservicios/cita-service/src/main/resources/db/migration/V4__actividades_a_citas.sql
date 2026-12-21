-- Actividad pasa a llamarse Cita (estudio de decoración).
-- Solo se renombra: los datos se conservan.

ALTER TABLE actividades RENAME TO citas;

-- nombres internos de PostgreSQL, para que no quede rastro de "actividades"
ALTER TABLE citas RENAME CONSTRAINT actividades_pkey TO citas_pkey;
ALTER SEQUENCE actividades_id_seq RENAME TO citas_id_seq;

-- tipos de venta → tipos de decoración
ALTER TABLE citas DROP CONSTRAINT actividades_tipo_check;

UPDATE citas SET tipo = CASE tipo
    WHEN 'EMAIL' THEN 'LLAMADA'
    WHEN 'TAREA' THEN 'VISITA'
    ELSE tipo
END;

ALTER TABLE citas ADD CONSTRAINT citas_tipo_check
    CHECK (tipo IN ('VISITA', 'REUNION', 'LLAMADA', 'ENTREGA'));
