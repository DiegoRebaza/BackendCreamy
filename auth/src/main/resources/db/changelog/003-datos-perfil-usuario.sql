--liquibase formatted sql

--changeset creamy:003 comment:Datos de perfil del usuario para el panel de administración
ALTER TABLE users
    ADD COLUMN nombre VARCHAR(50),
    ADD COLUMN apellidos VARCHAR(100),
    ADD COLUMN run VARCHAR(9),
    ADD COLUMN region VARCHAR(100),
    ADD COLUMN comuna VARCHAR(100),
    ADD COLUMN direccion VARCHAR(300);

UPDATE users SET nombre = 'Administrador', apellidos = 'Creamy' WHERE email = 'admincreamy@gmail.com';
