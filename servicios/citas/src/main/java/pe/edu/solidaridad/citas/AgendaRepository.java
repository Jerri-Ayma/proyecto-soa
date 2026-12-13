package pe.edu.solidaridad.citas;

import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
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

    Optional<Cita> reservar(long pacienteId, Turno turno, OffsetDateTime iniciada) {
        return jdbc.sql("""
                INSERT INTO citas.reservas (paciente_id, especialidad_id, inicio, modalidad, recepcion_iniciada_en)
                SELECT p.id, :especialidadId, :inicio, :modalidad, :iniciada
                FROM public.pacientes p
                WHERE p.id = :pacienteId AND p.activo
                FOR SHARE OF p
                RETURNING id, paciente_id, especialidad_id, inicio, estado, pago_registrado, modalidad,
                          (calificacion_satisfaccion IS NOT NULL) AS satisfaccion_registrada
                """)
                .param("pacienteId", pacienteId)
                .param("especialidadId", turno.especialidadId())
                .param("inicio", turno.fecha().atTime(turno.hora()))
                .param("modalidad", Objects.toString(turno.modalidad(), "PRESENCIAL"))
                .param("iniciada", iniciada)
                .query(Cita.class).optional();
    }

    boolean reenviarConfirmacion(long id) {
        return jdbc.sql("SELECT notificaciones.encolar_confirmacion_cita(:id, TRUE)")
                .param("id", id).query(Boolean.class).single();
    }

    List<CitaAgenda> agendaDelDia(LocalDate fecha, Long especialidadId, CitaAgenda.Estado estado) {
        return jdbc.sql("""
                SELECT r.id, p.nombres || ' ' || p.apellidos AS paciente,
                       e.id AS especialidad_id, e.nombre AS especialidad, r.inicio, r.estado
                FROM citas.reservas r
                JOIN citas.especialidades e ON e.id = r.especialidad_id
                JOIN public.pacientes p ON p.id = r.paciente_id
                WHERE r.inicio >= :inicio AND r.inicio < :finExclusivo
                  AND (:especialidadId IS NULL OR r.especialidad_id = :especialidadId)
                  AND (:estado IS NULL OR r.estado = :estado)
                ORDER BY r.inicio, r.id
                """).param("inicio", fecha.atStartOfDay())
                .param("finExclusivo", fecha.plusDays(1).atStartOfDay())
                .param("especialidadId", especialidadId, Types.BIGINT)
                .param("estado", estado == null ? null : estado.name(), Types.VARCHAR)
                .query(CitaAgenda.class).list();
    }

    Optional<Cita> porId(long id) {
        return jdbc.sql("""
                SELECT id, paciente_id, especialidad_id, inicio, estado, pago_registrado, modalidad,
                       (calificacion_satisfaccion IS NOT NULL) AS satisfaccion_registrada
                FROM citas.reservas WHERE id = :id
                """).param("id", id).query(Cita.class).optional();
    }

    List<Cita> porPaciente(long pacienteId) {
        return jdbc.sql("""
                SELECT id, paciente_id, especialidad_id, inicio, estado, pago_registrado, modalidad,
                       (calificacion_satisfaccion IS NOT NULL) AS satisfaccion_registrada
                FROM citas.reservas WHERE paciente_id = :pacienteId ORDER BY inicio, id
                """).param("pacienteId", pacienteId).query(Cita.class).list();
    }

    ReporteCitas reporte(LocalDate desde, LocalDate hasta) {
        List<ResultadoReporte> resultados = jdbc.sql("""
                WITH conteos AS (
                    SELECT GROUPING(e.id) AS resumen, e.id AS especialidad_id, e.nombre AS especialidad, r.modalidad,
                           count(*) AS total,
                           count(*) FILTER (WHERE r.estado = 'PROGRAMADA') AS programadas,
                           count(*) FILTER (WHERE r.estado = 'ATENDIDA') AS atendidas,
                           count(*) FILTER (WHERE r.estado = 'CANCELADA') AS canceladas,
                           count(*) FILTER (WHERE r.estado = 'NO_ASISTIO') AS inasistencias,
                           count(d.dias) AS citas_con_tiempo,
                           round(avg(d.dias), 2) AS dias_hasta_atencion,
                           count(r.calificacion_satisfaccion) AS respuestas,
                           round(avg(r.calificacion_satisfaccion), 2) AS satisfaccion_promedio
                    FROM citas.reservas r JOIN citas.especialidades e ON e.id = r.especialidad_id
                    CROSS JOIN LATERAL (
                        SELECT CASE WHEN r.estado = 'ATENDIDA'
                            THEN EXTRACT(EPOCH FROM (r.atendida_en - r.reservada_en)) / 86400 END AS dias
                    ) d
                    WHERE r.inicio >= :inicio AND r.inicio < :finExclusivo
                    GROUP BY GROUPING SETS ((), (e.id, e.nombre, r.modalidad))
                )
                SELECT conteos.*, round(100.0 * canceladas / nullif(total, 0), 2) AS tasa_cancelacion,
                       round(100.0 * inasistencias / nullif(atendidas + inasistencias, 0), 2) AS tasa_inasistencia
                FROM conteos
                ORDER BY resumen DESC, especialidad, modalidad
                """)
                .param("inicio", desde.atStartOfDay())
                .param("finExclusivo", hasta.plusDays(1).atStartOfDay())
                .query((rs, row) -> {
                    var indicadores = new IndicadoresCitas(rs.getBigDecimal("tasa_cancelacion"),
                            rs.getBigDecimal("tasa_inasistencia"), rs.getBigDecimal("dias_hasta_atencion"),
                            rs.getLong("citas_con_tiempo"));
                    var satisfaccion = new ResumenCitas.Satisfaccion(rs.getBigDecimal("satisfaccion_promedio"),
                            rs.getLong("respuestas"));
                    var resumen = new ResumenCitas(rs.getLong("programadas"), rs.getLong("atendidas"),
                            rs.getLong("canceladas"), rs.getLong("inasistencias"), indicadores, satisfaccion);
                    return new ResultadoReporte(rs.getLong("especialidad_id"), rs.getString("especialidad"),
                            rs.getString("modalidad"), resumen);
                }).list();
        List<ReporteCitas.Fila> desglose = new ArrayList<>();
        for (ResultadoReporte fila : resultados.subList(1, resultados.size())) {
            ResumenCitas conteo = fila.conteo();
            desglose.add(new ReporteCitas.Fila(fila.especialidadId(), fila.especialidad(), fila.modalidad(),
                    conteo.programadas(), conteo.atendidas(), conteo.canceladas(), conteo.inasistencias(),
                    conteo.indicadores()));
        }
        return new ReporteCitas(resultados.getFirst().conteo(), desglose);
    }

    IndicadoresAdmision indicadoresAdmision(OffsetDateTime desde, OffsetDateTime hasta) {
        return jdbc.sql("""
                SELECT r.muestras AS registros, r.promedio_ms AS registro_ms,
                       a.muestras AS reservas, a.promedio_ms AS reserva_ms
                FROM (
                    SELECT count(*) AS muestras,
                           round(avg(extract(epoch FROM (ocurrida_en - registro_iniciado_en)) * 1000))::bigint AS promedio_ms
                    FROM public.flujo_registro_eventos
                    WHERE tipo = 'REGISTRADO' AND registro_iniciado_en <= ocurrida_en
                      AND ocurrida_en >= :desde AND ocurrida_en < :hasta
                ) r CROSS JOIN (
                    SELECT count(*) AS muestras,
                           round(avg(extract(epoch FROM (ocurrida_en - recepcion_iniciada_en)) * 1000))::bigint AS promedio_ms
                    FROM citas.flujo_eventos
                    WHERE tipo = 'RESERVADA' AND recepcion_iniciada_en <= ocurrida_en
                      AND ocurrida_en >= :desde AND ocurrida_en < :hasta
                ) a
                """).param("desde", desde).param("hasta", hasta)
                .query((rs, fila) -> new IndicadoresAdmision(
                        new IndicadoresAdmision.Medicion(rs.getLong("registros"), rs.getObject("registro_ms", Long.class)),
                        new IndicadoresAdmision.Medicion(rs.getLong("reservas"), rs.getObject("reserva_ms", Long.class))
                )).single();
    }

    private record ResultadoReporte(long especialidadId, String especialidad, String modalidad, ResumenCitas conteo) {}

    Optional<Cita> reprogramar(long id, Turno nuevo, LocalDateTime ahora) {
        return jdbc.sql("""
                UPDATE citas.reservas
                SET especialidad_id = :especialidadId, inicio = :inicio,
                    modalidad = COALESCE(:modalidad, modalidad)
                WHERE id = :id AND estado = 'PROGRAMADA' AND inicio > :ahora AND NOT pago_registrado
                RETURNING id, paciente_id, especialidad_id, inicio, estado, pago_registrado, modalidad,
                          (calificacion_satisfaccion IS NOT NULL) AS satisfaccion_registrada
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

    boolean registrarInasistencia(long id, LocalDateTime limite) {
        return jdbc.sql("""
                UPDATE citas.reservas SET estado = 'NO_ASISTIO'
                WHERE id = :id AND estado = 'PROGRAMADA' AND inicio <= :limite AND anulacion_pendiente_id IS NULL
                """).param("id", id).param("limite", limite).update() == 1;
    }

    boolean registrarSatisfaccion(String token, int calificacion) {
        return jdbc.sql("""
                UPDATE citas.reservas SET calificacion_satisfaccion = :calificacion
                WHERE encuesta_huella = sha256(convert_to(:token, 'UTF8'))
                  AND encuesta_vence_en > clock_timestamp()
                  AND estado = 'ATENDIDA' AND calificacion_satisfaccion IS NULL
                """).param("token", token).param("calificacion", calificacion).update() == 1;
    }
}
