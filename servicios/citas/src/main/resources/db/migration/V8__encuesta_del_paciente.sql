ALTER TABLE citas.reservas ADD COLUMN encuesta_huella BYTEA UNIQUE,
    ADD COLUMN encuesta_vence_en TIMESTAMPTZ;

ALTER TABLE notificaciones.mensajes ADD COLUMN token_encuesta UUID;
ALTER TABLE notificaciones.mensajes DROP CONSTRAINT mensajes_tipo_check;
ALTER TABLE notificaciones.mensajes ADD CONSTRAINT mensajes_tipo_check
    CHECK (tipo IN ('REGISTRO_PACIENTE', 'RECETA_EMITIDA', 'ENCUESTA_SATISFACCION'));

CREATE FUNCTION citas.invitar_a_encuesta() RETURNS trigger
LANGUAGE plpgsql AS $$
DECLARE
    correo_paciente TEXT;
    token UUID;
BEGIN
    SELECT btrim(p.correo) INTO correo_paciente
    FROM public.pacientes p WHERE p.id = NEW.paciente_id;

    IF correo_paciente ~* '@[^@]+[.]test$' THEN
        token := gen_random_uuid();
        NEW.encuesta_huella := sha256(convert_to(token::text, 'UTF8'));
        NEW.encuesta_vence_en := statement_timestamp() + INTERVAL '7 days';

        INSERT INTO notificaciones.mensajes
            (canal, tipo, referencia_id, destinatario, asunto, contenido, token_encuesta)
        VALUES ('CORREO', 'ENCUESTA_SATISFACCION', NEW.id, correo_paciente,
                'Encuesta de atención CITA-' || NEW.id,
                'Califica la atención que recibiste. El enlace vence en 7 días y admite una sola respuesta.',
                token);
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER invitar_a_encuesta
    BEFORE UPDATE OF estado ON citas.reservas
    FOR EACH ROW
    WHEN (NEW.estado = 'ATENDIDA' AND NEW.calificacion_satisfaccion IS NULL AND NEW.encuesta_huella IS NULL)
    EXECUTE FUNCTION citas.invitar_a_encuesta();

-- Genera invitaciones para atenciones de demostración que todavía no tienen respuesta.
UPDATE citas.reservas AS r SET estado = r.estado
FROM public.pacientes p
WHERE p.id = r.paciente_id AND btrim(p.correo) ~* '@[^@]+[.]test$'
  AND r.estado = 'ATENDIDA' AND r.calificacion_satisfaccion IS NULL;
