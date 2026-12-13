CREATE OR REPLACE FUNCTION caja.seguir_comprobante() RETURNS trigger
LANGUAGE plpgsql AS $$
DECLARE
    codigo TEXT := caja.codigo_comprobante(NEW.tipo, NEW.id);
BEGIN
    IF TG_OP = 'INSERT' THEN
        INSERT INTO citas.facturacion_eventos (comprobante_id, codigo, tipo, ocurrida_en)
        VALUES (NEW.id, codigo, 'EMITIDO', NEW.registrado_en);
        IF EXISTS (SELECT 1 FROM citas.reservas WHERE id = NEW.cita_id AND estado = 'ATENDIDA') THEN
            INSERT INTO citas.facturacion_eventos (comprobante_id, codigo, tipo, ocurrida_en)
            VALUES (NEW.id, codigo, 'CERRADO', NEW.registrado_en);
        END IF;
    ELSIF OLD.anulado_en IS NULL AND NEW.anulado_en IS NOT NULL THEN
        IF EXISTS (SELECT 1 FROM citas.flujo_eventos WHERE cita_id = NEW.cita_id AND tipo = 'RESERVADA') THEN
            UPDATE citas.reservas SET anulacion_pendiente_id = NEW.id WHERE id = NEW.cita_id;
        ELSE
            -- Las citas anteriores al BPM no tienen una instancia que pueda compensarlas.
            UPDATE citas.reservas SET pago_registrado = FALSE WHERE id = NEW.cita_id;
        END IF;
        INSERT INTO citas.facturacion_eventos (comprobante_id, codigo, tipo, ocurrida_en)
        VALUES (NEW.id, codigo, 'ANULADO', NEW.anulado_en);
    END IF;
    RETURN NEW;
END;
$$;
