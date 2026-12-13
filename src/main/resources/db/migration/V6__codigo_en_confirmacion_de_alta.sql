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
            (canal, tipo, referencia_id, destinatario, asunto, contenido, habilitada)
        VALUES ('CORREO', 'REGISTRO_PACIENTE', NEW.id, btrim(NEW.correo),
                'Confirmación de registro',
                'Hola, ' || NEW.nombres || '. Tu registro en el Policlínico Solidaridad está confirmado. Tu código de ficha es PAC-' || NEW.id || '.',
                FALSE);
    END IF;
    RETURN NEW;
END;
$$;
