package pe.edu.solidaridad.citas;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class RegistroEventos {
    enum Tipo { REGISTRADO, PUBLICADO, RETIRADO }

    record Evento(long id, long pacienteId, Tipo tipo, OffsetDateTime ocurridaEn,
                  OffsetDateTime registroIniciadoEn, Boolean requiereCorreo) {}

    private final JdbcClient jdbc;

    RegistroEventos(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    Optional<Evento> siguiente() {
        return jdbc.sql("""
                SELECT e.id, e.paciente_id, e.tipo, e.ocurrida_en, e.registro_iniciado_en, e.requiere_correo
                FROM public.flujo_registro_eventos e
                WHERE e.procesada_en IS NULL AND NOT EXISTS (
                    SELECT 1 FROM public.flujo_registro_eventos anterior
                    WHERE anterior.paciente_id = e.paciente_id AND anterior.id < e.id AND anterior.procesada_en IS NULL
                )
                ORDER BY e.id
                LIMIT 1 FOR UPDATE OF e SKIP LOCKED
                """).query(Evento.class).optional();
    }

    void confirmar(long id) {
        jdbc.sql("UPDATE public.flujo_registro_eventos SET procesada_en = clock_timestamp() WHERE id = :id")
                .param("id", id).update();
    }

    List<Evento> aplicados(long id) {
        return jdbc.sql("""
                SELECT id, paciente_id, tipo, ocurrida_en, registro_iniciado_en, requiere_correo
                FROM public.flujo_registro_eventos WHERE paciente_id = :id AND procesada_en IS NOT NULL ORDER BY id
                """).param("id", id).query(Evento.class).list();
    }
}
