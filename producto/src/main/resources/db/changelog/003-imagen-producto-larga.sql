--liquibase formatted sql

--changeset creamy:003 comment:Permite guardar fotos subidas desde el panel (data URL) además de rutas
ALTER TABLE productos MODIFY COLUMN imagen LONGTEXT;
