ALTER TABLE caja.pagos DROP CONSTRAINT pagos_cita_id_key;
ALTER TABLE caja.pagos ADD COLUMN anulado_en TIMESTAMPTZ,
    ADD COLUMN anulado_por VARCHAR(40),
    ADD COLUMN motivo_anulacion VARCHAR(250);
ALTER TABLE caja.pagos ADD CONSTRAINT ck_pago_anulacion CHECK (
    (anulado_en IS NULL AND anulado_por IS NULL AND motivo_anulacion IS NULL)
    OR (anulado_en IS NOT NULL AND anulado_por IS NOT NULL AND motivo_anulacion IS NOT NULL
        AND btrim(motivo_anulacion) <> '')
);
CREATE UNIQUE INDEX uq_pago_vigente_cita ON caja.pagos (cita_id) WHERE anulado_en IS NULL;

CREATE VIEW caja.comprobantes_auditoria AS
SELECT id AS comprobante_id, cita_id, 'EMITIDO'::text AS accion,
       usuario, registrado_en AS registrada_en, NULL::text AS motivo
FROM caja.pagos
UNION ALL
SELECT id, cita_id, 'ANULADO', anulado_por, anulado_en, motivo_anulacion
FROM caja.pagos WHERE anulado_en IS NOT NULL;

CREATE FUNCTION caja.codigo_comprobante(tipo TEXT, id BIGINT) RETURNS TEXT
LANGUAGE SQL IMMUTABLE AS $$
    SELECT (CASE WHEN tipo = 'BOLETA' THEN 'BOL-' ELSE 'FAC-' END) || id;
$$;

CREATE FUNCTION caja.seguir_comprobante() RETURNS trigger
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
        UPDATE citas.reservas SET pago_registrado = FALSE WHERE id = NEW.cita_id;
        INSERT INTO citas.facturacion_eventos (comprobante_id, codigo, tipo, ocurrida_en)
        VALUES (NEW.id, codigo, 'ANULADO', NEW.anulado_en);
    END IF;
    RETURN NEW;
END;
$$;
CREATE TRIGGER seguir_comprobante
    AFTER INSERT OR UPDATE OF anulado_en ON caja.pagos
    FOR EACH ROW EXECUTE FUNCTION caja.seguir_comprobante();

CREATE FUNCTION caja.cerrar_facturacion() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    INSERT INTO citas.facturacion_eventos (comprobante_id, codigo, tipo, ocurrida_en)
    SELECT p.id, caja.codigo_comprobante(p.tipo, p.id), 'CERRADO', clock_timestamp()
    FROM caja.pagos p WHERE p.cita_id = NEW.id AND p.anulado_en IS NULL
      AND EXISTS (SELECT 1 FROM citas.facturacion_eventos WHERE comprobante_id = p.id AND tipo = 'EMITIDO');
    RETURN NEW;
END;
$$;
CREATE TRIGGER cerrar_facturacion AFTER UPDATE OF estado ON citas.reservas
    FOR EACH ROW WHEN (OLD.estado = 'PROGRAMADA' AND NEW.estado IN ('ATENDIDA', 'NO_ASISTIO'))
    EXECUTE FUNCTION caja.cerrar_facturacion();

-- Los comprobantes aún anulables entran al flujo en la actualización.
INSERT INTO citas.facturacion_eventos (comprobante_id, codigo, tipo, ocurrida_en)
SELECT p.id, caja.codigo_comprobante(p.tipo, p.id), 'EMITIDO', p.registrado_en
FROM caja.pagos p JOIN citas.reservas r ON r.id = p.cita_id WHERE r.estado = 'PROGRAMADA';
