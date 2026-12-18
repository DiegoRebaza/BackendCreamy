--liquibase formatted sql

--changeset creamy:004 comment:Permite fotos subidas desde el panel (data URL) en los blogs
ALTER TABLE blogs MODIFY COLUMN imagen LONGTEXT;
