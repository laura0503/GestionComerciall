-- Quién va a la cita: el email de una persona del equipo.
-- Los usuarios viven en el monolito (otra BD), así que no hay clave foránea.
-- Puede estar vacío: sin asignar (y las citas que ya había)
ALTER TABLE citas ADD COLUMN responsable VARCHAR(255);
