-- Completa el indicador de las citas que ya tienen un comprobante.
UPDATE citas.reservas r SET pago_registrado = TRUE
FROM caja.pagos p WHERE p.cita_id = r.id AND NOT r.pago_registrado;

CREATE FUNCTION caja.reflejar_pago_en_cita() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    UPDATE citas.reservas SET pago_registrado = TRUE WHERE id = NEW.cita_id;
    RETURN NEW;
END;
$$;

-- El comprobante y el indicador quedan confirmados en la misma transacción.
CREATE TRIGGER reflejar_pago_en_cita
    AFTER INSERT ON caja.pagos
    FOR EACH ROW EXECUTE FUNCTION caja.reflejar_pago_en_cita();
