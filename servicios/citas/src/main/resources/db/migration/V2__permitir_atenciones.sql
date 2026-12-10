ALTER TABLE citas.reservas DROP CONSTRAINT ck_reserva_estado;
ALTER TABLE citas.reservas ADD CONSTRAINT ck_reserva_estado
    CHECK (estado IN ('PROGRAMADA', 'CANCELADA', 'ATENDIDA'));

DROP INDEX citas.uq_reserva_turno_programado;
CREATE UNIQUE INDEX uq_reserva_turno_ocupado
    ON citas.reservas (especialidad_id, inicio)
    WHERE estado IN ('PROGRAMADA', 'ATENDIDA');

-- Mantiene la transición del estado en el esquema propietario de las citas.
CREATE FUNCTION citas.atender_reserva(
    p_cita BIGINT, p_paciente BIGINT, p_inicio TIMESTAMP WITHOUT TIME ZONE, p_especialidad BIGINT
) RETURNS BOOLEAN
LANGUAGE SQL VOLATILE
AS $$
    WITH cambios AS (
        UPDATE citas.reservas
        SET estado = 'ATENDIDA'
        WHERE id = p_cita AND paciente_id = p_paciente AND inicio = p_inicio
          AND especialidad_id = p_especialidad AND estado = 'PROGRAMADA'
        RETURNING id
    )
    SELECT EXISTS (SELECT 1 FROM cambios);
$$;
