-- V2: copia LOCAL de las empresas (solo el id y el nombre), rellenada con los eventos de Kafka
-- (topic "empresas"). La dueña de las empresas sigue siendo empresa-service: aquí solo se lee
CREATE TABLE copia_empresas (
    id     BIGINT PRIMARY KEY,        -- el MISMO id que en empresa-service (NO se genera aquí)
    nombre VARCHAR(255) NOT NULL
);
