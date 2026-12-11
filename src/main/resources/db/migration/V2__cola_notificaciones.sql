CREATE SCHEMA IF NOT EXISTS notificaciones;

CREATE TABLE notificaciones.mensajes (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    canal VARCHAR(12) NOT NULL CHECK (canal IN ('CORREO', 'FARMACIA')),
    tipo VARCHAR(25) NOT NULL CHECK (tipo IN ('REGISTRO_PACIENTE', 'RECETA_EMITIDA')),
    referencia_id BIGINT NOT NULL,
    destinatario VARCHAR(254) NOT NULL,
    asunto VARCHAR(150) NOT NULL,
    contenido TEXT NOT NULL,
    creado_en TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    publicado_en TIMESTAMPTZ,
    UNIQUE (canal, tipo, referencia_id)
);

CREATE INDEX ix_mensajes_pendientes
    ON notificaciones.mensajes (id) WHERE publicado_en IS NULL;

CREATE INDEX ix_mensajes_bandeja
    ON notificaciones.mensajes (canal, publicado_en DESC, id DESC) WHERE publicado_en IS NOT NULL;

CREATE FUNCTION notificaciones.encolar_alta() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    IF btrim(NEW.correo) ~* '@[^@]+[.]test$' THEN
        INSERT INTO notificaciones.mensajes
            (canal, tipo, referencia_id, destinatario, asunto, contenido)
        VALUES ('CORREO', 'REGISTRO_PACIENTE', NEW.id, btrim(NEW.correo),
                'Confirmación de registro',
                'Hola, ' || NEW.nombres || '. Tu registro en el Policlínico Solidaridad está confirmado.');
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER notificar_alta_paciente
    AFTER INSERT ON public.pacientes
    FOR EACH ROW EXECUTE FUNCTION notificaciones.encolar_alta();
