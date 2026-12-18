--liquibase formatted sql

--changeset creamy:004 comment:Solo se atiende la Región Metropolitana, la región ya no se guarda
ALTER TABLE users DROP COLUMN region;
