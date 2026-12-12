package pe.edu.solidaridad.clinica;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class HistoriaRepository {

    private static final ZoneId LIMA = ZoneId.of("America/Lima");
    private static final String LETRAS_ES = "áéíóúüÁÉÍÓÚÜÑ";
    private static final String LETRAS_BUSQUEDA = "aeiouuaeiouuñ";

    record EstadoCita(String estado, boolean pagoRegistrado) {}

    private static final RowMapper<Consulta> MAPA = (rs, fila) -> new Consulta(
            rs.getLong("id"), rs.getLong("paciente_id"), rs.getLong("cita_id"), rs.getString("medico"),
            rs.getObject("registrada_en", OffsetDateTime.class), rs.getString("motivo"), rs.getString("sintomas"),
            rs.getString("diagnostico"), rs.getString("observaciones"), rs.getString("modalidad"));

    private final JdbcClient jdbc;

    HistoriaRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    List<BusquedaConsultas.Resultado> buscar(String dni, String nombre, LocalDate fecha, int limite, long offset) {
        var sql = new StringBuilder("""
                SELECT c.id AS consulta_id, c.paciente_id, c.cita_id, c.registrada_en,
                       p.dni, p.nombres, p.apellidos
                FROM clinica.consultas c JOIN public.pacientes p ON p.id = c.paciente_id
                WHERE TRUE
                """);
        var parametros = new HashMap<String, Object>();
        if (!dni.isEmpty()) {
            sql.append(" AND p.dni = :dni");
            parametros.put("dni", dni);
        }
        if (!nombre.isEmpty()) {
            sql.append("""
                     AND lower(translate(p.nombres || ' ' || p.apellidos, :letras, :equivalentes))
                         LIKE lower(translate(:patron, :letras, :equivalentes)) ESCAPE '!'
                    """);
            parametros.put("letras", LETRAS_ES);
            parametros.put("equivalentes", LETRAS_BUSQUEDA);
            parametros.put("patron", "%" + nombre.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%");
        }
        if (fecha != null) {
            sql.append(" AND c.registrada_en >= :desde AND c.registrada_en < :hasta");
            parametros.put("desde", fecha.atStartOfDay(LIMA).toOffsetDateTime());
            parametros.put("hasta", fecha.plusDays(1).atStartOfDay(LIMA).toOffsetDateTime());
        }
        sql.append(" ORDER BY c.registrada_en DESC, c.id DESC LIMIT :limite OFFSET :offset");
        parametros.put("limite", limite);
        parametros.put("offset", offset);
        return jdbc.sql(sql.toString()).params(parametros).query((rs, fila) -> new BusquedaConsultas.Resultado(
                rs.getLong("consulta_id"), rs.getLong("paciente_id"), rs.getLong("cita_id"),
                rs.getString("dni"), rs.getString("nombres"), rs.getString("apellidos"),
                rs.getObject("registrada_en", OffsetDateTime.class))).list();
    }

    boolean pacienteExiste(long pacienteId) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM public.pacientes WHERE id = :id)")
                .param("id", pacienteId).query(Boolean.class).single();
    }

    List<Consulta> historia(long pacienteId) {
        return jdbc.sql("""
                SELECT c.id, c.paciente_id, c.cita_id, c.medico, c.registrada_en,
                       c.motivo, c.sintomas, c.diagnostico, c.observaciones, r.modalidad
                FROM clinica.consultas c JOIN citas.reservas r ON r.id = c.cita_id
                WHERE c.paciente_id = :pacienteId ORDER BY c.registrada_en DESC, c.id DESC
                """).param("pacienteId", pacienteId).query(MAPA).list();
    }

    Optional<Consulta> consulta(long pacienteId, long id) {
        return jdbc.sql("""
                SELECT c.id, c.paciente_id, c.cita_id, c.medico, c.registrada_en,
                       c.motivo, c.sintomas, c.diagnostico, c.observaciones, r.modalidad
                FROM clinica.consultas c JOIN citas.reservas r ON r.id = c.cita_id
                WHERE c.id = :id AND c.paciente_id = :pacienteId
                """).param("id", id).param("pacienteId", pacienteId).query(MAPA).optional();
    }

    boolean atender(long pacienteId, NuevaConsulta solicitud) {
        return jdbc.sql("SELECT citas.atender_reserva(:cita, :paciente, :inicio, :especialidad)")
                .param("cita", solicitud.citaId()).param("paciente", pacienteId)
                .param("inicio", solicitud.inicioCita()).param("especialidad", solicitud.especialidadId())
                .query(Boolean.class).single();
    }

    Optional<EstadoCita> estadoCita(long pacienteId, long citaId) {
        return jdbc.sql("""
                SELECT estado, pago_registrado FROM citas.reservas WHERE id = :citaId AND paciente_id = :pacienteId
                """).param("citaId", citaId).param("pacienteId", pacienteId).query(EstadoCita.class).optional();
    }

    Consulta guardar(long pacienteId, String medico, NuevaConsulta solicitud) {
        return jdbc.sql("""
                WITH nueva AS (
                    INSERT INTO clinica.consultas (paciente_id, cita_id, medico, motivo, sintomas, diagnostico, observaciones)
                    VALUES (:pacienteId, :citaId, :medico, :motivo, :sintomas, :diagnostico, :observaciones)
                    RETURNING id, paciente_id, cita_id, medico, registrada_en, motivo, sintomas, diagnostico, observaciones
                )
                SELECT nueva.*, r.modalidad FROM nueva JOIN citas.reservas r ON r.id = nueva.cita_id
                """)
                .param("pacienteId", pacienteId).param("citaId", solicitud.citaId()).param("medico", medico)
                .param("motivo", solicitud.motivo().strip()).param("sintomas", opcional(solicitud.sintomas()))
                .param("diagnostico", solicitud.diagnostico().strip())
                .param("observaciones", opcional(solicitud.observaciones()))
                .query(MAPA).single();
    }

    private static String opcional(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }
}
