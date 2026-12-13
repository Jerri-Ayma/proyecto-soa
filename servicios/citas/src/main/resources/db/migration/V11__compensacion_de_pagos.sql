ALTER TABLE citas.reservas ADD COLUMN anulacion_pendiente_id BIGINT;
ALTER TABLE citas.reservas ADD CONSTRAINT ck_reserva_compensacion
    CHECK (anulacion_pendiente_id IS NULL OR (estado = 'PROGRAMADA' AND pago_registrado));

ALTER TABLE citas.flujo_eventos
    ADD COLUMN anulacion_id BIGINT,
    ADD COLUMN clave_confirmacion UUID,
    ADD COLUMN reintentar_en TIMESTAMPTZ;
ALTER TABLE citas.flujo_eventos ADD CONSTRAINT ck_evento_compensacion
    CHECK ((anulacion_id IS NULL AND clave_confirmacion IS NULL)
        OR (tipo = 'PAGO_ANULADO' AND anulacion_id IS NOT NULL AND clave_confirmacion IS NOT NULL));
CREATE UNIQUE INDEX uq_compensacion_anulacion ON citas.flujo_eventos (anulacion_id)
    WHERE anulacion_id IS NOT NULL;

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
          AND anulacion_pendiente_id IS NULL
        RETURNING id
    )
    SELECT EXISTS (SELECT 1 FROM cambios);
$$;

CREATE OR REPLACE FUNCTION citas.registrar_evento_atencion() RETURNS trigger
LANGUAGE plpgsql AS $$
DECLARE
    evento TEXT;
    momento TIMESTAMPTZ := clock_timestamp();
BEGIN
    IF TG_OP = 'INSERT' THEN
        IF NEW.estado = 'PROGRAMADA' THEN
            INSERT INTO citas.flujo_eventos (cita_id, tipo, ocurrida_en, recepcion_iniciada_en)
            VALUES (NEW.id, 'RESERVADA', momento, NEW.recepcion_iniciada_en);
        END IF;
        RETURN NEW;
    END IF;

    IF NEW.anulacion_pendiente_id IS NOT NULL AND OLD.anulacion_pendiente_id IS NULL THEN
        INSERT INTO citas.flujo_eventos (cita_id, tipo, ocurrida_en, anulacion_id, clave_confirmacion)
        VALUES (NEW.id, 'PAGO_ANULADO', momento, NEW.anulacion_pendiente_id, gen_random_uuid());
    ELSIF OLD.estado IS DISTINCT FROM NEW.estado
       AND NEW.estado IN ('ATENDIDA', 'CANCELADA', 'NO_ASISTIO') THEN
        evento := NEW.estado;
        IF evento = 'ATENDIDA' THEN
            momento := coalesce(NEW.atendida_en, momento);
        END IF;
    ELSIF OLD.anulacion_pendiente_id IS NULL
       AND OLD.pago_registrado IS DISTINCT FROM NEW.pago_registrado AND NEW.estado = 'PROGRAMADA' THEN
        evento := CASE WHEN NEW.pago_registrado THEN 'PAGADA' ELSE 'PAGO_ANULADO' END;
    END IF;

    IF evento IS NOT NULL AND EXISTS (
        SELECT 1 FROM citas.flujo_eventos WHERE cita_id = NEW.id AND tipo = 'RESERVADA'
    ) THEN
        INSERT INTO citas.flujo_eventos (cita_id, tipo, ocurrida_en) VALUES (NEW.id, evento, momento);
    END IF;
    RETURN NEW;
END;
$$;

DROP TRIGGER registrar_evento_atencion ON citas.reservas;
CREATE TRIGGER registrar_evento_atencion
    AFTER INSERT OR UPDATE OF estado, pago_registrado, anulacion_pendiente_id ON citas.reservas
    FOR EACH ROW EXECUTE FUNCTION citas.registrar_evento_atencion();
