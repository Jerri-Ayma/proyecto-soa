package pe.edu.solidaridad.citas;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
class AgendaService {

    private static final int MINUTOS_TURNO = 30;

    private final AgendaRepository agenda;
    private final PacienteClient pacientes;
    private final Clock reloj;

    AgendaService(AgendaRepository agenda, PacienteClient pacientes, Clock reloj) {
        this.agenda = agenda;
        this.pacientes = pacientes;
        this.reloj = reloj;
    }

    List<Especialidad> especialidades() {
        return agenda.especialidades();
    }

    List<LocalTime> disponibles(long especialidadId, LocalDate fecha) {
        verificarEspecialidad(especialidadId);
        return agenda.disponibles(especialidadId, fecha, LocalDateTime.now(reloj));
    }

    Cita reservar(NuevaCita solicitud) {
        OffsetDateTime iniciada = OffsetDateTime.now(reloj);
        pacientes.verificarExistencia(solicitud.pacienteId());
        verificarTurno(solicitud.turno(), LocalDateTime.now(reloj));
        try {
            return agenda.reservar(solicitud.pacienteId(), solicitud.turno(), iniciada)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.CONFLICT, "La ficha del paciente está inactiva o fue eliminada."));
        } catch (DuplicateKeyException error) {
            throw turnoOcupado();
        }
    }

    void reenviarConfirmacion(long id) {
        if (agenda.reenviarConfirmacion(id)) return;
        porId(id);
        throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Se requiere una cita futura programada y una ficha activa con correo de prueba.");
    }

    List<CitaAgenda> agendaDelDia(LocalDate fecha, Long especialidadId, CitaAgenda.Estado estado) {
        verificarRango(fecha, fecha);
        return agenda.agendaDelDia(fecha, especialidadId, estado);
    }

    Cita porId(long id) {
        return agenda.porId(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cita no encontrada."));
    }

    List<Cita> porPaciente(long pacienteId) {
        pacientes.verificarExistencia(pacienteId);
        return agenda.porPaciente(pacienteId);
    }

    ReporteCitas reporte(LocalDate desde, LocalDate hasta) {
        verificarRango(desde, hasta);
        return agenda.reporte(desde, hasta);
    }

    IndicadoresAdmision indicadoresAdmision(LocalDate desde, LocalDate hasta) {
        verificarRango(desde, hasta);
        return agenda.indicadoresAdmision(desde.atStartOfDay(reloj.getZone()).toOffsetDateTime(),
                hasta.plusDays(1).atStartOfDay(reloj.getZone()).toOffsetDateTime());
    }

    private static void verificarRango(LocalDate desde, LocalDate hasta) {
        if (hasta.isBefore(desde) || desde.getYear() < 1 || hasta.getYear() > 9999) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona un rango de fechas válido.");
        }
    }

    Cita reprogramar(long id, Turno nuevo) {
        LocalDateTime ahora = LocalDateTime.now(reloj);
        verificarTurno(nuevo, ahora);
        try {
            return agenda.reprogramar(id, nuevo, ahora).orElseThrow(() -> citaNoEditable(id));
        } catch (DuplicateKeyException error) {
            throw turnoOcupado();
        }
    }

    void cancelar(long id) {
        if (agenda.cancelar(id, LocalDateTime.now(reloj))) return;
        Cita cita = porId(id);
        if ("CANCELADA".equals(cita.estado())) return;
        throw new ResponseStatusException(HttpStatus.CONFLICT, cita.pagoRegistrado()
                ? "La cita ya tiene un pago registrado y no se puede cancelar."
                : "La cita ya comenzó o ya fue atendida.");
    }

    void registrarInasistencia(long id) {
        LocalDateTime limite = LocalDateTime.now(reloj).minusMinutes(MINUTOS_TURNO);
        if (agenda.registrarInasistencia(id, limite)) return;
        if ("NO_ASISTIO".equals(porId(id).estado())) return;
        throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Solo puedes registrar la inasistencia de una cita programada cuyo turno ya terminó.");
    }

    void registrarSatisfaccion(String token, int calificacion) {
        if (!agenda.registrarSatisfaccion(token, calificacion)) {
            throw new ResponseStatusException(HttpStatus.GONE,
                    "Este enlace ya se usó, venció o no está disponible.");
        }
    }

    private void verificarEspecialidad(long especialidadId) {
        if (!agenda.existeEspecialidad(especialidadId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Especialidad no encontrada.");
        }
    }

    private void verificarTurno(Turno turno, LocalDateTime ahora) {
        verificarEspecialidad(turno.especialidadId());
        if (!turno.fecha().atTime(turno.hora()).isAfter(ahora) || !agenda.horarioConfigurado(turno)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El turno debe ser futuro y estar en la agenda.");
        }
    }

    private ResponseStatusException citaNoEditable(long id) {
        Cita cita = porId(id);
        return new ResponseStatusException(HttpStatus.CONFLICT, cita.pagoRegistrado()
                ? "La cita ya tiene un pago registrado y no se puede reprogramar."
                : "Solo se puede reprogramar una cita futura y programada.");
    }

    private static ResponseStatusException turnoOcupado() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "El turno ya está reservado.");
    }
}
