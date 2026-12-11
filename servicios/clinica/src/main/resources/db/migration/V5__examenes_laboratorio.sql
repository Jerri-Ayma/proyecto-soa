CREATE TABLE clinica.examenes (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    consulta_id BIGINT NOT NULL REFERENCES clinica.consultas(id),
    nombre VARCHAR(150) NOT NULL CHECK (btrim(nombre) <> ''),
    solicitado_por VARCHAR(40) NOT NULL,
    solicitado_en TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resultado VARCHAR(4000) CHECK (resultado IS NULL OR btrim(resultado) <> ''),
    registrado_por VARCHAR(40),
    registrado_en TIMESTAMPTZ,
    CONSTRAINT ck_examen_resultado_completo CHECK (
        (resultado IS NULL AND registrado_por IS NULL AND registrado_en IS NULL)
        OR (resultado IS NOT NULL AND registrado_por IS NOT NULL AND registrado_en IS NOT NULL)
    )
);

CREATE INDEX ix_examen_consulta ON clinica.examenes (consulta_id, id);
CREATE INDEX ix_examen_pendiente ON clinica.examenes (id) WHERE resultado IS NULL;
