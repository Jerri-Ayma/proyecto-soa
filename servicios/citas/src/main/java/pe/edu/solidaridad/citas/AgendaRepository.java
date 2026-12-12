package pe.edu.solidaridad.citas;

import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class AgendaRepository {

    private final JdbcClient jdbc;

    AgendaRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    List<Especialidad> especialidades() {
        return jdbc.sql("SELECT id, nombre FROM citas.especialidades ORDER BY nombre")
                .query(Especialidad.class).list();
    }

    boolean existeEspecialidad(long id) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM citas.especialidades WHERE id = :id)")
                .param("id", id).query(Boolean.class).single();
    }

    List<LocalTime> disponibles(long especialidadId, LocalDate fecha, LocalDateTime ahora) {
        return jdbc.sql("""
                SELECT h.hora
                FROM citas.horarios h
                WHERE h.especialidad_id = :especialidadId AND h.dia_semana = :dia
                  AND :fecha + h.hora > :ahora
                  AND NOT EXISTS (
                      SELECT 1 FROM citas.reservas r
                      WHERE r.especialidad_id = h.especialidad_id
                        AND r.inicio = :fecha + h.hora
                        AND r.estado IN ('PROGRAMADA', 'ATENDIDA')
                  )
                ORDER BY h.hora
                """)
                .param("especialidadId", especialidadId)
                .param("dia", fecha.getDayOfWeek().getValue())
                .param("fecha", fecha)
                .param("ahora", ahora)
                .query((rs, row) -> rs.getObject("hora", LocalTime.class)).list();
    }

    boolean horarioConfigurado(Turno turno) {
        return jdbc.sql("""
                SELECT EXISTS (
                    SELECT 1 FROM citas.horarios
                    WHERE especialidad_id = :especialidadId AND dia_semana = :dia AND hora = :hora
                )
                """)
                .param("especialidadId", turno.especialidadId())
                .param("dia", turno.fecha().getDayOfWeek().getValue())
                .param("hora", turno.hora())
                .query(Boolean.class).single();
    }

    Optional<Cita> reservar(long pacienteId, Turno turno) {
        return jdbc.sql("""
                INSERT INTO citas.reservas (paciente_id, especialidad_id, inicio, modalidad)
                SELECT p.id, :especialidadId, :inicio, :modalidad
                FROM public.pacientes p
                WHERE p.id = :pacienteId AND p.activo
                FOR SHARE OF p
                RETURNING id, paciente_id, especialidad_id, inicio, estado, pago_registrado, modalidad
                """)
                .param("pacienteId", pacienteId)
                .param("especialidadId", turno.especialidadId())
                .param("inicio", turno.fecha().atTime(turno.hora()))
                .param("modalidad", Objects.toString(turno.modalidad(), "PRESENCIAL"))
                .query(Cita.class).optional();
    }

    Optional<Cita> porId(long id) {
        return jdbc.sql("""
                SELECT id, paciente_id, especialidad_id, inicio, estado, pago_registrado, modalidad
                FROM citas.reservas WHERE id = :id
                """).param("id", id).query(Cita.class).optional();
    }

    List<Cita> porPaciente(long pacienteId) {
        return jdbc.sql("""
                SELECT id, paciente_id, especialidad_id, inicio, estado, pago_registrado, modalidad
                FROM citas.reservas WHERE paciente_id = :pacienteId ORDER BY inicio, id
                """).param("pacienteId", pacienteId).query(Cita.class).list();
    }

    List<ReporteCitas.Fila> desglosar(LocalDate desde, LocalDate hasta) {
        return jdbc.sql("""
                SELECT e.id AS especialidad_id, e.nombre AS especialidad, r.modalidad,
                       count(*) FILTER (WHERE r.estado = 'PROGRAMADA') AS programadas,
                       count(*) FILTER (WHERE r.estado = 'ATENDIDA') AS atendidas,
                       count(*) FILTER (WHERE r.estado = 'CANCELADA') AS canceladas
                FROM citas.reservas r JOIN citas.especialidades e ON e.id = r.especialidad_id
                WHERE r.inicio >= :inicio AND r.inicio < :finExclusivo
                GROUP BY e.id, e.nombre, r.modalidad
                ORDER BY e.nombre, r.modalidad
                """)
                .param("inicio", desde.atStartOfDay())
                .param("finExclusivo", hasta.plusDays(1).atStartOfDay())
                .query(ReporteCitas.Fila.class).list();
    }

    Optional<Cita> reprogramar(long id, Turno nuevo, LocalDateTime ahora) {
        return jdbc.sql("""
                UPDATE citas.reservas
                SET especialidad_id = :especialidadId, inicio = :inicio,
                    modalidad = COALESCE(:modalidad, modalidad)
                WHERE id = :id AND estado = 'PROGRAMADA' AND inicio > :ahora AND NOT pago_registrado
                RETURNING id, paciente_id, especialidad_id, inicio, estado, pago_registrado, modalidad
                """)
                .param("id", id)
                .param("especialidadId", nuevo.especialidadId())
                .param("inicio", nuevo.fecha().atTime(nuevo.hora()))
                .param("modalidad", Objects.toString(nuevo.modalidad(), null), Types.VARCHAR)
                .param("ahora", ahora)
                .query(Cita.class).optional();
    }

    boolean cancelar(long id, LocalDateTime ahora) {
        return jdbc.sql("""
                UPDATE citas.reservas SET estado = 'CANCELADA'
                WHERE id = :id AND estado = 'PROGRAMADA' AND inicio > :ahora AND NOT pago_registrado
                """).param("id", id).param("ahora", ahora).update() == 1;
    }
}
