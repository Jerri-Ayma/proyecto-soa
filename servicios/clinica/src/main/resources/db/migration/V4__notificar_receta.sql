CREATE FUNCTION clinica.encolar_receta() RETURNS trigger
LANGUAGE plpgsql AS $$
DECLARE
    correo_paciente TEXT;
    detalle TEXT;
    codigo TEXT := 'REC-' || NEW.id;
BEGIN
    SELECT btrim(p.correo) INTO correo_paciente
    FROM clinica.consultas c
    JOIN public.pacientes p ON p.id = c.paciente_id
    WHERE c.id = NEW.consulta_id;

    INSERT INTO notificaciones.mensajes
        (canal, tipo, referencia_id, destinatario, asunto, contenido)
    VALUES ('FARMACIA', 'RECETA_EMITIDA', NEW.id, 'Farmacia',
            codigo || ' emitida', 'Consulta el estado actual de esta receta en Farmacia → Recetas.');

    IF correo_paciente ~* '@[^@]+[.]test$' THEN
        SELECT string_agg(
            nombre || ' · Dosis: ' || dosis || ' · Frecuencia: ' || frecuencia || ' · Duración: ' || duracion,
            E'\n' ORDER BY posicion)
        INTO detalle
        FROM clinica.receta_medicamentos
        WHERE receta_id = NEW.id;

        INSERT INTO notificaciones.mensajes
            (canal, tipo, referencia_id, destinatario, asunto, contenido)
        VALUES ('CORREO', 'RECETA_EMITIDA', NEW.id, correo_paciente,
                'Receta digital ' || codigo,
                'Tu receta digital de demostración está disponible.' || E'\n\n' || coalesce(detalle, ''));
    END IF;
    RETURN NEW;
END;
$$;

-- El evento se genera al confirmar la receta, cuando sus medicamentos ya existen.
CREATE CONSTRAINT TRIGGER notificar_receta
    AFTER INSERT ON clinica.recetas
    DEFERRABLE INITIALLY DEFERRED
    FOR EACH ROW EXECUTE FUNCTION clinica.encolar_receta();
