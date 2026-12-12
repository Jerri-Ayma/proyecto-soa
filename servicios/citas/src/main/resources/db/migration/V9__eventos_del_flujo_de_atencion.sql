CREATE SCHEMA IF NOT EXISTS bpm;

ALTER TABLE citas.reservas ADD COLUMN recepcion_iniciada_en TIMESTAMPTZ;

CREATE TABLE citas.flujo_eventos (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    cita_id BIGINT NOT NULL REFERENCES citas.reservas(id),
    tipo VARCHAR(12) NOT NULL CHECK (tipo IN ('RESERVADA', 'PAGADA', 'ATENDIDA', 'CANCELADA', 'NO_ASISTIO')),
    ocurrida_en TIMESTAMPTZ NOT NULL,
    recepcion_iniciada_en TIMESTAMPTZ,
    procesada_en TIMESTAMPTZ,
    UNIQUE (cita_id, tipo)
);

CREATE INDEX ix_flujo_pendiente ON citas.flujo_eventos (id) WHERE procesada_en IS NULL;
CREATE INDEX ix_flujo_pendiente_cita ON citas.flujo_eventos (cita_id, id) WHERE procesada_en IS NULL;

CREATE FUNCTION citas.registrar_evento_atencion() RETURNS trigger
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

    IF OLD.estado IS DISTINCT FROM NEW.estado
       AND NEW.estado IN ('ATENDIDA', 'CANCELADA', 'NO_ASISTIO') THEN
        evento := NEW.estado;
        IF evento = 'ATENDIDA' THEN
            momento := coalesce(NEW.atendida_en, momento);
        END IF;
    ELSIF NOT OLD.pago_registrado AND NEW.pago_registrado AND NEW.estado = 'PROGRAMADA' THEN
        evento := 'PAGADA';
    END IF;

    IF evento IS NOT NULL AND EXISTS (
        SELECT 1 FROM citas.flujo_eventos WHERE cita_id = NEW.id AND tipo = 'RESERVADA'
    ) THEN
        INSERT INTO citas.flujo_eventos (cita_id, tipo, ocurrida_en)
        VALUES (NEW.id, evento, momento);
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER registrar_evento_atencion
    AFTER INSERT OR UPDATE OF estado, pago_registrado ON citas.reservas
    FOR EACH ROW EXECUTE FUNCTION citas.registrar_evento_atencion();
