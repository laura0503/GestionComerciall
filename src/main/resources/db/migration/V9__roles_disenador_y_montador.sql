-- Roles del estudio: COMERCIAL pasa a llamarse DISENADOR y aparece MONTADOR.
-- Los usuarios que eran COMERCIAL conservan sus permisos con el nombre nuevo
ALTER TABLE usuarios DROP CONSTRAINT usuarios_rol_check;

UPDATE usuarios SET rol = 'DISENADOR' WHERE rol = 'COMERCIAL';

ALTER TABLE usuarios ADD CONSTRAINT usuarios_rol_check
    CHECK (rol IN ('ADMIN', 'DISENADOR', 'MONTADOR'));
