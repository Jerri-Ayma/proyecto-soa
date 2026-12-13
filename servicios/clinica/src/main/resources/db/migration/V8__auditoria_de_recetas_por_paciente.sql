ALTER TABLE clinica.accesos_auditoria
    DROP CONSTRAINT accesos_auditoria_accion_check,
    DROP CONSTRAINT accesos_auditoria_check;

ALTER TABLE clinica.accesos_auditoria
    ADD CONSTRAINT accesos_auditoria_accion_check
        CHECK (accion IN ('HISTORIA', 'CONSULTA', 'RECETA', 'RECETAS', 'EXAMENES', 'DERIVACIONES')),
    ADD CONSTRAINT accesos_auditoria_consulta_check
        CHECK ((accion IN ('HISTORIA', 'RECETAS')) = (consulta_id IS NULL));
