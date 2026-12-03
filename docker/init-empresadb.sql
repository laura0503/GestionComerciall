-- crea la base de datos de empresa-service.
-- Docker la ejecuta SOLO la primera vez que arranca PostgreSQL (con el volumen vacío).
-- gestiondb no hace falta crearla: ya la crea POSTGRES_DB en docker-compose.yml
CREATE DATABASE empresadb;
