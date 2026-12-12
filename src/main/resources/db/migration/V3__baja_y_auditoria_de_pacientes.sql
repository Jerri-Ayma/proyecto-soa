ALTER TABLE public.pacientes ADD COLUMN activo BOOLEAN NOT NULL DEFAULT TRUE;

-- El historial conserva el identificador incluso si la ficha se elimina.
CREATE TABLE public.pacientes_auditoria (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    paciente_id BIGINT NOT NULL,
    accion VARCHAR(16) NOT NULL CHECK (accion IN ('CREADO', 'EDITADO', 'ELIMINADO', 'DESACTIVADO')),
    usuario VARCHAR(40) NOT NULL,
    registrada_en TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX ix_pacientes_auditoria_ficha ON public.pacientes_auditoria (paciente_id, id);

CREATE FUNCTION public.paciente_tiene_vinculos(p_id BIGINT) RETURNS BOOLEAN
LANGUAGE plpgsql AS $$
BEGIN
    IF to_regclass('citas.reservas') IS NOT NULL THEN
        IF EXISTS (SELECT 1 FROM citas.reservas WHERE paciente_id = p_id) THEN
            RETURN TRUE;
        END IF;
    END IF;
    IF to_regclass('clinica.consultas') IS NOT NULL THEN
        RETURN EXISTS (SELECT 1 FROM clinica.consultas WHERE paciente_id = p_id);
    END IF;
    RETURN FALSE;
END;
$$;

CREATE FUNCTION notificaciones.retira_alta_paciente() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    DELETE FROM notificaciones.mensajes
    WHERE canal = 'CORREO' AND tipo = 'REGISTRO_PACIENTE' AND referencia_id = OLD.id;
    RETURN OLD;
END;
$$;

CREATE TRIGGER retirar_alta_paciente
    AFTER DELETE ON public.pacientes
    FOR EACH ROW EXECUTE FUNCTION notificaciones.retira_alta_paciente();
