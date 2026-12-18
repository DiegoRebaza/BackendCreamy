--liquibase formatted sql

--changeset creamy:004 comment:Control de stock de productos
ALTER TABLE productos ADD COLUMN stock INT NOT NULL DEFAULT 20;
