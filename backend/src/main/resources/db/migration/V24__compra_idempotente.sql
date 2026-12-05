-- Evita registrar dos veces la misma compra cuando se repite la peticion
alter table compra add column clave_idempotencia varchar(80) unique;
