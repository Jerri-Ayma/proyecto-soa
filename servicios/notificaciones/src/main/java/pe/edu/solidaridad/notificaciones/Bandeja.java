package pe.edu.solidaridad.notificaciones;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Repository;

@Repository
class Bandeja {

    enum Canal { CORREO, FARMACIA }

    record Mensaje(long id, long referenciaId, String destinatario, String asunto,
                   String contenido, OffsetDateTime publicadoEn, UUID tokenEncuesta) {}

    private final JdbcClient db;

    Bandeja(JdbcClient db) {
        this.db = db;
    }

    @Scheduled(fixedDelay = 2000)
    void publicarPendientes() {
        db.sql("""
                WITH lote AS (
                    SELECT id FROM notificaciones.mensajes
                    WHERE publicado_en IS NULL AND habilitada
                    ORDER BY id
                    LIMIT 50
                    FOR UPDATE SKIP LOCKED
                )
                UPDATE notificaciones.mensajes m
                SET publicado_en = CURRENT_TIMESTAMP
                FROM lote
                WHERE m.id = lote.id
                """).update();
    }

    List<Mensaje> ultimos(Canal canal) {
        return db.sql("""
                SELECT id, referencia_id, destinatario, asunto, contenido, publicado_en, token_encuesta
                FROM notificaciones.mensajes
                WHERE canal = :canal AND publicado_en IS NOT NULL
                ORDER BY publicado_en DESC, id DESC
                LIMIT 50
                """)
                .param("canal", canal.name())
                .query((rs, row) -> new Mensaje(
                        rs.getLong("id"), rs.getLong("referencia_id"), rs.getString("destinatario"),
                        rs.getString("asunto"), rs.getString("contenido"),
                        rs.getObject("publicado_en", OffsetDateTime.class), rs.getObject("token_encuesta", UUID.class)))
                .list();
    }
}
