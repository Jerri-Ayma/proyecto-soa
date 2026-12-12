CREATE TABLE clinica.accesos_auditoria (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    paciente_id BIGINT NOT NULL CHECK (paciente_id > 0),
    consulta_id BIGINT CHECK (consulta_id > 0),
    accion VARCHAR(16) NOT NULL CHECK (accion IN ('HISTORIA', 'CONSULTA', 'RECETA', 'EXAMENES')),
    usuario VARCHAR(40) NOT NULL CHECK (btrim(usuario) <> ''),
    registrada_en TIMESTAMPTZ NOT NULL DEFAULT clock_timestamp(),
    CHECK ((accion = 'HISTORIA') = (consulta_id IS NULL))
);

CREATE INDEX ix_accesos_auditoria_paciente
    ON clinica.accesos_auditoria (paciente_id, registrada_en DESC, id DESC);
