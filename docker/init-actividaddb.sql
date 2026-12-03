-- crea la base de datos de actividad-service.
-- Docker la ejecuta SOLO la primera vez que arranca PostgreSQL (con el volumen vacío).
-- Si tu volumen ya existía, la base de datos hay que crearla a mano (una sola vez)
CREATE DATABASE actividaddb;
