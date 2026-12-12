ALTER TABLE citas.reservas DROP CONSTRAINT ck_reserva_estado;
ALTER TABLE citas.reservas ADD CONSTRAINT ck_reserva_estado
    CHECK (estado IN ('PROGRAMADA', 'CANCELADA', 'ATENDIDA', 'NO_ASISTIO'));

-- Las reservas anteriores conservan un origen desconocido.
ALTER TABLE citas.reservas ADD COLUMN reservada_en TIMESTAMPTZ,
    ADD COLUMN atendida_en TIMESTAMPTZ;
ALTER TABLE citas.reservas ALTER COLUMN reservada_en SET DEFAULT CURRENT_TIMESTAMP;

CREATE OR REPLACE FUNCTION citas.atender_reserva(
    p_cita BIGINT, p_paciente BIGINT, p_inicio TIMESTAMP WITHOUT TIME ZONE, p_especialidad BIGINT
) RETURNS BOOLEAN
LANGUAGE SQL VOLATILE
AS $$
    WITH cambios AS (
        UPDATE citas.reservas
        SET estado = 'ATENDIDA', atendida_en = clock_timestamp()
        WHERE id = p_cita AND paciente_id = p_paciente AND inicio = p_inicio
          AND especialidad_id = p_especialidad AND estado = 'PROGRAMADA' AND pago_registrado
        RETURNING id
    )
    SELECT EXISTS (SELECT 1 FROM cambios);
$$;
