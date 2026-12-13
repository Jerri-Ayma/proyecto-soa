package pe.edu.solidaridad.caja;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class CajaRepository {

    private static final String COLUMNAS = """
            id, cita_id, paciente, dni, especialidad, inicio_cita, importe, metodo, tipo, usuario, registrado_en,
            anulado_en, anulado_por, motivo_anulacion,
            (anulado_en IS NULL AND EXISTS (
                SELECT 1 FROM citas.reservas r WHERE r.id = caja.pagos.cita_id AND r.estado = 'PROGRAMADA'
            )) AS anulable
            """;
    private static final RowMapper<Comprobante> MAPA = (rs, fila) -> new Comprobante(
            rs.getLong("id"), rs.getLong("cita_id"), rs.getString("paciente"), rs.getString("dni"),
            rs.getString("especialidad"), rs.getObject("inicio_cita", LocalDateTime.class), rs.getBigDecimal("importe"),
            Comprobante.Metodo.valueOf(rs.getString("metodo")), Comprobante.Tipo.valueOf(rs.getString("tipo")),
            rs.getString("usuario"), rs.getObject("registrado_en", OffsetDateTime.class),
            rs.getObject("anulado_en", OffsetDateTime.class), rs.getString("anulado_por"),
            rs.getString("motivo_anulacion"), rs.getBoolean("anulable"));

    private final JdbcClient jdbc;

    CajaRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    Optional<CitaCaja> cita(long id) {
        return jdbc.sql("""
                SELECT r.id, p.nombres || ' ' || p.apellidos AS paciente, p.dni, e.id AS especialidad_id,
                       e.nombre AS especialidad, r.inicio, r.estado, t.importe AS tarifa,
                       (r.anulacion_pendiente_id IS NOT NULL) AS compensacion_pendiente
                FROM citas.reservas r
                JOIN public.pacientes p ON p.id = r.paciente_id
                JOIN citas.especialidades e ON e.id = r.especialidad_id
                LEFT JOIN caja.tarifas t ON t.especialidad_id = e.id
                WHERE r.id = :id
                """).param("id", id).query(CitaCaja.class).optional();
    }

    boolean bloquearCita(long id) {
        return jdbc.sql("SELECT id FROM citas.reservas WHERE id = :id FOR UPDATE")
                .param("id", id).query(Long.class).optional().isPresent();
    }

    boolean confirmaAnulacion(long evento, UUID clave) {
        return jdbc.sql("""
                SELECT EXISTS (
                    SELECT 1 FROM citas.flujo_eventos e
                    JOIN caja.pagos p ON p.id = e.anulacion_id AND p.cita_id = e.cita_id
                    WHERE e.id = :evento AND e.clave_confirmacion = :clave AND e.procesada_en IS NULL
                      AND p.anulado_en IS NOT NULL
                )
                """).param("evento", evento).param("clave", clave).query(Boolean.class).single();
    }

    Optional<Comprobante> porCita(long id) {
        return jdbc.sql("SELECT " + COLUMNAS + "FROM caja.pagos WHERE cita_id = :id AND anulado_en IS NULL")
                .param("id", id).query(MAPA).optional();
    }

    Optional<Comprobante> comprobante(long id) {
        return jdbc.sql("SELECT " + COLUMNAS + "FROM caja.pagos WHERE id = :id")
                .param("id", id).query(MAPA).optional();
    }

    List<Comprobante> recientes() {
        return jdbc.sql("SELECT " + COLUMNAS + "FROM caja.pagos ORDER BY id DESC LIMIT 50")
                .query(MAPA).list();
    }

    Optional<Comprobante> guardar(CitaCaja cita, NuevoPago pago, String usuario) {
        return jdbc.sql("""
                INSERT INTO caja.pagos (cita_id, paciente, dni, especialidad, inicio_cita, importe, metodo, tipo, usuario)
                VALUES (:citaId, :paciente, :dni, :especialidad, :inicio, :importe, :metodo, :tipo, :usuario)
                ON CONFLICT (cita_id) WHERE anulado_en IS NULL DO NOTHING
                RETURNING
                """ + COLUMNAS)
                .param("citaId", cita.id()).param("paciente", cita.paciente()).param("dni", cita.dni())
                .param("especialidad", cita.especialidad()).param("inicio", cita.inicio()).param("importe", cita.tarifa())
                .param("metodo", pago.metodo().name()).param("tipo", pago.tipo().name()).param("usuario", usuario)
                .query(MAPA).optional();
    }

    Optional<Comprobante> anular(long id, String motivo, String usuario) {
        return jdbc.sql("""
                UPDATE caja.pagos SET anulado_en = clock_timestamp(), anulado_por = :usuario, motivo_anulacion = :motivo
                WHERE id = :id AND anulado_en IS NULL
                RETURNING
                """ + COLUMNAS).param("id", id).param("motivo", motivo).param("usuario", usuario)
                .query(MAPA).optional();
    }
}
