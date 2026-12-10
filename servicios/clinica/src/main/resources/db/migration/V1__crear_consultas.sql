CREATE TABLE clinica.consultas (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    paciente_id BIGINT NOT NULL REFERENCES public.pacientes(id),
    cita_id BIGINT NOT NULL UNIQUE REFERENCES citas.reservas(id),
    medico VARCHAR(40) NOT NULL,
    registrada_en TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    motivo VARCHAR(200) NOT NULL CHECK (btrim(motivo) <> ''),
    sintomas VARCHAR(2000),
    diagnostico VARCHAR(1000) NOT NULL CHECK (btrim(diagnostico) <> ''),
    observaciones VARCHAR(2000)
);

CREATE INDEX ix_consulta_paciente_fecha
    ON clinica.consultas (paciente_id, registrada_en DESC, id DESC);
