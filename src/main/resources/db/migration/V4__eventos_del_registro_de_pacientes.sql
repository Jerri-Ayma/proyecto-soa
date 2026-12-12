ALTER TABLE public.pacientes ADD COLUMN registro_iniciado_en TIMESTAMPTZ;

CREATE TABLE public.flujo_registro_eventos (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    paciente_id BIGINT NOT NULL CHECK (paciente_id > 0),
    tipo VARCHAR(12) NOT NULL CHECK (tipo IN ('REGISTRADO', 'PUBLICADO', 'RETIRADO')),
    ocurrida_en TIMESTAMPTZ NOT NULL,
    registro_iniciado_en TIMESTAMPTZ,
    requiere_correo BOOLEAN,
    procesada_en TIMESTAMPTZ,
    UNIQUE (paciente_id, tipo),
    CHECK ((tipo = 'REGISTRADO') = (requiere_correo IS NOT NULL))
);

CREATE INDEX ix_registro_eventos_pendientes ON public.flujo_registro_eventos (id) WHERE procesada_en IS NULL;
CREATE INDEX ix_registro_eventos_pendientes_ficha
    ON public.flujo_registro_eventos (paciente_id, id) WHERE procesada_en IS NULL;
CREATE INDEX ix_registro_eventos_fecha ON public.flujo_registro_eventos (ocurrida_en) WHERE tipo = 'REGISTRADO';

CREATE OR REPLACE FUNCTION notificaciones.encolar_alta() RETURNS trigger
LANGUAGE plpgsql AS $$
DECLARE
    correo_prueba BOOLEAN := coalesce(btrim(NEW.correo) ~* '@[^@]+[.]test$', false);
BEGIN
    INSERT INTO public.flujo_registro_eventos
        (paciente_id, tipo, ocurrida_en, registro_iniciado_en, requiere_correo)
    VALUES (NEW.id, 'REGISTRADO', clock_timestamp(), NEW.registro_iniciado_en, correo_prueba);

    IF correo_prueba THEN
        INSERT INTO notificaciones.mensajes
            (canal, tipo, referencia_id, destinatario, asunto, contenido)
        VALUES ('CORREO', 'REGISTRO_PACIENTE', NEW.id, btrim(NEW.correo),
                'Confirmación de registro',
                'Hola, ' || NEW.nombres || '. Tu registro en el Policlínico Solidaridad está confirmado.');
    END IF;
    RETURN NEW;
END;
$$;

CREATE FUNCTION notificaciones.seguir_confirmacion_de_registro() RETURNS trigger
LANGUAGE plpgsql AS $$
DECLARE
    evento TEXT;
    momento TIMESTAMPTZ;
BEGIN
    IF OLD.canal = 'CORREO' AND OLD.tipo = 'REGISTRO_PACIENTE' AND OLD.publicado_en IS NULL THEN
        IF TG_OP = 'DELETE' THEN
            evento := 'RETIRADO';
            momento := clock_timestamp();
        ELSIF NEW.publicado_en IS NOT NULL THEN
            evento := 'PUBLICADO';
            momento := NEW.publicado_en;
        END IF;
        IF evento IS NOT NULL AND EXISTS (
            SELECT 1 FROM public.flujo_registro_eventos
            WHERE paciente_id = OLD.referencia_id AND tipo = 'REGISTRADO'
        ) THEN
            INSERT INTO public.flujo_registro_eventos (paciente_id, tipo, ocurrida_en)
            VALUES (OLD.referencia_id, evento, momento)
            ON CONFLICT (paciente_id, tipo) DO NOTHING;
        END IF;
    END IF;
    RETURN NULL;
END;
$$;

CREATE TRIGGER seguir_confirmacion_de_registro
    AFTER UPDATE OF publicado_en OR DELETE ON notificaciones.mensajes
    FOR EACH ROW EXECUTE FUNCTION notificaciones.seguir_confirmacion_de_registro();
