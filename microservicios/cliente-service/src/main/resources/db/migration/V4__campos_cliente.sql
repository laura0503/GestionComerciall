-- Campos del cliente de un estudio de decoración:
-- fuera sector y estado (eran de ventas), dentro teléfono y email (opcionales)

ALTER TABLE clientes DROP COLUMN sector;
ALTER TABLE clientes DROP COLUMN estado;

ALTER TABLE clientes ADD COLUMN telefono VARCHAR(20);
ALTER TABLE clientes ADD COLUMN email    VARCHAR(255);
