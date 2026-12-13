ALTER TABLE notificaciones.mensajes DROP CONSTRAINT mensajes_tipo_check;
ALTER TABLE notificaciones.mensajes ADD CONSTRAINT mensajes_tipo_check
    CHECK (tipo IN ('REGISTRO_PACIENTE', 'RECETA_EMITIDA', 'ENCUESTA_SATISFACCION',
                    'RESERVA_CITA', 'REENVIO_RESERVA'));

ALTER TABLE notificaciones.mensajes DROP CONSTRAINT mensajes_canal_tipo_referencia_id_key;
CREATE UNIQUE INDEX uq_mensajes_originales ON notificaciones.mensajes (canal, tipo, referencia_id)
    WHERE tipo <> 'REENVIO_RESERVA';

CREATE FUNCTION notificaciones.encolar_confirmacion_cita(cita_id BIGINT, es_reenvio BOOLEAN)
RETURNS BOOLEAN LANGUAGE plpgsql AS $$
BEGIN
    INSERT INTO notificaciones.mensajes
        (canal, tipo, referencia_id, destinatario, asunto, contenido)
    SELECT 'CORREO', CASE WHEN es_reenvio THEN 'REENVIO_RESERVA' ELSE 'RESERVA_CITA' END,
           r.id, btrim(p.correo), 'Confirmación de reserva CITA-' || r.id,
           'Tu cita CITA-' || r.id || ' de ' || e.nombre || ' está programada para el '
               || to_char(r.inicio, 'DD/MM/YYYY "a las" HH24:MI') || ' (hora de Lima).'
    FROM citas.reservas r
    JOIN public.pacientes p ON p.id = r.paciente_id
    JOIN citas.especialidades e ON e.id = r.especialidad_id
    WHERE r.id = cita_id AND r.estado = 'PROGRAMADA' AND p.activo
      AND btrim(p.correo) ~* '@[^@]+[.]test$'
      AND (NOT es_reenvio OR r.inicio > (statement_timestamp() AT TIME ZONE 'America/Lima'))
    FOR SHARE OF r, p;

    RETURN FOUND;
END;
$$;

CREATE FUNCTION notificaciones.confirmar_reserva_nueva() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    PERFORM notificaciones.encolar_confirmacion_cita(NEW.id, FALSE);
    RETURN NEW;
END;
$$;

CREATE TRIGGER confirmar_reserva_nueva
    AFTER INSERT ON citas.reservas
    FOR EACH ROW EXECUTE FUNCTION notificaciones.confirmar_reserva_nueva();
