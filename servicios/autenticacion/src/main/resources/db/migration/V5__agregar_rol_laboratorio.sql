ALTER TABLE autenticacion.usuarios DROP CONSTRAINT usuarios_rol_check;
ALTER TABLE autenticacion.usuarios ADD CONSTRAINT usuarios_rol_check
    CHECK (rol IN ('ADMIN', 'RECEPCION', 'MEDICO', 'FARMACIA', 'CAJA', 'LABORATORIO'));
