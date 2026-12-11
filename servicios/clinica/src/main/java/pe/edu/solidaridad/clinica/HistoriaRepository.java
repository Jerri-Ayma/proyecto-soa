package pe.edu.solidaridad.clinica;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class HistoriaRepository {

    record EstadoCita(String estado, boolean pagoRegistrado) {}

    private static final RowMapper<Consulta> MAPA = (rs, fila) -> new Consulta(
            rs.getLong("id"), rs.getLong("paciente_id"), rs.getLong("cita_id"), rs.getString("medico"),
            rs.getObject("registrada_en", OffsetDateTime.class), rs.getString("motivo"), rs.getString("sintomas"),
            rs.getString("diagnostico"), rs.getString("observaciones"), rs.getString("modalidad"));

    private final JdbcClient jdbc;

    HistoriaRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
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
