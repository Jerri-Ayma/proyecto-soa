package pe.edu.solidaridad.citas;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class FlujoEventos {
    enum Tipo { RESERVADA, PAGADA, PAGO_ANULADO, ATENDIDA, CANCELADA, NO_ASISTIO }

    record Evento(long id, long citaId, Tipo tipo, OffsetDateTime ocurridaEn, OffsetDateTime recepcionIniciadaEn) {}

    private final JdbcClient jdbc;

    FlujoEventos(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    Optional<Evento> siguiente() {
        return jdbc.sql("""
                SELECT e.id, e.cita_id, e.tipo, e.ocurrida_en, e.recepcion_iniciada_en
                FROM citas.flujo_eventos e
                WHERE e.procesada_en IS NULL AND NOT EXISTS (
                    SELECT 1 FROM citas.flujo_eventos anterior
                    WHERE anterior.cita_id = e.cita_id AND anterior.id < e.id AND anterior.procesada_en IS NULL
                )
                ORDER BY e.id
                LIMIT 1 FOR UPDATE OF e SKIP LOCKED
                """).query(Evento.class).optional();
    }

    void confirmar(long id) {
        jdbc.sql("UPDATE citas.flujo_eventos SET procesada_en = clock_timestamp() WHERE id = :id")
                .param("id", id).update();
    }

    List<Evento> aplicados(long citaId) {
        return jdbc.sql("""
                SELECT id, cita_id, tipo, ocurrida_en, recepcion_iniciada_en
                FROM citas.flujo_eventos WHERE cita_id = :id AND procesada_en IS NOT NULL ORDER BY id
                """).param("id", citaId).query(Evento.class).list();
    }
}
