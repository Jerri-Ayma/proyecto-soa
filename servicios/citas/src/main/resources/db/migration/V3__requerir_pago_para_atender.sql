ALTER TABLE citas.reservas ADD COLUMN pago_registrado BOOLEAN NOT NULL DEFAULT FALSE;

CREATE OR REPLACE FUNCTION citas.atender_reserva(
    p_cita BIGINT, p_paciente BIGINT, p_inicio TIMESTAMP WITHOUT TIME ZONE, p_especialidad BIGINT
) RETURNS BOOLEAN
LANGUAGE SQL VOLATILE
AS $$
    WITH cambios AS (
        UPDATE citas.reservas
        SET estado = 'ATENDIDA'
        WHERE id = p_cita AND paciente_id = p_paciente AND inicio = p_inicio
          AND especialidad_id = p_especialidad AND estado = 'PROGRAMADA' AND pago_registrado
        RETURNING id
    )
    SELECT EXISTS (SELECT 1 FROM cambios);
$$;
