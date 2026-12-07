-- V3: los usuarios se pueden DESACTIVAR (quitarles el acceso sin borrarlos, para conservar
-- quién hizo qué). Los que ya existen quedan activos (DEFAULT TRUE)
ALTER TABLE usuarios ADD COLUMN activo BOOLEAN NOT NULL DEFAULT TRUE;
