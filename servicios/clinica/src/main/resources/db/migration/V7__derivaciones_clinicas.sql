CREATE TABLE clinica.derivaciones (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    consulta_id BIGINT NOT NULL REFERENCES clinica.consultas(id),
    especialidad_id BIGINT NOT NULL REFERENCES citas.especialidades(id),
    motivo VARCHAR(500) NOT NULL CHECK (btrim(motivo) <> ''),
    medico VARCHAR(40) NOT NULL,
    registrada_en TIMESTAMPTZ NOT NULL DEFAULT clock_timestamp()
);

CREATE INDEX derivaciones_consulta_idx ON clinica.derivaciones (consulta_id, id);

ALTER TABLE clinica.accesos_auditoria DROP CONSTRAINT accesos_auditoria_accion_check;
ALTER TABLE clinica.accesos_auditoria ADD CONSTRAINT accesos_auditoria_accion_check
    CHECK (accion IN ('HISTORIA', 'CONSULTA', 'RECETA', 'EXAMENES', 'DERIVACIONES'));
