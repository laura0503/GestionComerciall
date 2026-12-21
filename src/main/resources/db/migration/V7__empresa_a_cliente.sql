-- Empresa pasa a llamarse Cliente. Solo se renombra: los datos se conservan.

-- copia local de los clientes (la rellena Kafka)
ALTER TABLE copia_empresas RENAME TO copia_clientes;
ALTER TABLE copia_clientes RENAME CONSTRAINT copia_empresas_pkey TO copia_clientes_pkey;

-- columna que dice de qué cliente es cada contacto y cada proyecto
ALTER TABLE contacto RENAME COLUMN empresas_id TO cliente_id;
ALTER TABLE proyecto RENAME COLUMN empresa_id TO cliente_id;
