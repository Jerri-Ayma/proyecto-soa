ALTER TABLE citas.flujo_eventos DROP CONSTRAINT flujo_eventos_tipo_check,
    DROP CONSTRAINT flujo_eventos_cita_id_tipo_key;
ALTER TABLE citas.flujo_eventos ADD CONSTRAINT flujo_eventos_tipo_check
    CHECK (tipo IN ('RESERVADA', 'PAGADA', 'PAGO_ANULADO', 'ATENDIDA', 'CANCELADA', 'NO_ASISTIO'));
CREATE UNIQUE INDEX uq_evento_reserva ON citas.flujo_eventos (cita_id) WHERE tipo = 'RESERVADA';
CREATE INDEX ix_eventos_atencion_cita ON citas.flujo_eventos (cita_id, id);

CREATE TABLE citas.facturacion_eventos (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    comprobante_id BIGINT NOT NULL CHECK (comprobante_id > 0),
    codigo VARCHAR(24) NOT NULL,
    tipo VARCHAR(8) NOT NULL CHECK (tipo IN ('EMITIDO', 'ANULADO', 'CERRADO')),
    ocurrida_en TIMESTAMPTZ NOT NULL,
    procesada_en TIMESTAMPTZ,
    UNIQUE (comprobante_id, tipo)
);
CREATE INDEX ix_facturacion_pendiente ON citas.facturacion_eventos (id) WHERE procesada_en IS NULL;
CREATE INDEX ix_facturacion_pendiente_comprobante
    ON citas.facturacion_eventos (comprobante_id, id) WHERE procesada_en IS NULL;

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

    IF OLD.estado IS DISTINCT FROM NEW.estado
       AND NEW.estado IN ('ATENDIDA', 'CANCELADA', 'NO_ASISTIO') THEN
        evento := NEW.estado;
        IF evento = 'ATENDIDA' THEN
            momento := coalesce(NEW.atendida_en, momento);
        END IF;
    ELSIF OLD.pago_registrado IS DISTINCT FROM NEW.pago_registrado AND NEW.estado = 'PROGRAMADA' THEN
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
