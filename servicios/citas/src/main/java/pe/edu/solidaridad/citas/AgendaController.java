package pe.edu.solidaridad.citas;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.net.URI;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
class AgendaController {

    private final AgendaService agenda;

    AgendaController(AgendaService agenda) {
        this.agenda = agenda;
    }

    @GetMapping("/especialidades")
    List<Especialidad> especialidades() {
        return agenda.especialidades();
    }

    @GetMapping("/reportes/citas")
    ResponseEntity<ResumenCitas> resumir(
            @RequestParam("desde") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam("hasta") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(agenda.reporte(desde, hasta).resumen());
    }

    @GetMapping("/reportes/citas/desglose")
    ResponseEntity<ReporteCitas> reporte(
            @RequestParam("desde") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam("hasta") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(agenda.reporte(desde, hasta));
    }

    @GetMapping("/citas/disponibilidad")
    List<LocalTime> disponibles(@RequestParam("especialidadId") @Positive long especialidadId,
            @RequestParam("fecha") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return agenda.disponibles(especialidadId, fecha);
    }

    @GetMapping("/reportes/admision")
    ResponseEntity<IndicadoresAdmision> indicadoresAdmision(
            @RequestParam("desde") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam("hasta") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(agenda.indicadoresAdmision(desde, hasta));
    }

    @GetMapping("/citas")
    ResponseEntity<List<CitaAgenda>> agendaDelDia(
            @RequestParam("fecha") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(value = "especialidadId", required = false) @Positive Long especialidadId,
            @RequestParam(value = "estado", required = false) CitaAgenda.Estado estado) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(agenda.agendaDelDia(fecha, especialidadId, estado));
    }

    @PostMapping("/citas")
    ResponseEntity<Cita> reservar(@RequestBody @Valid NuevaCita solicitud) {
        Cita cita = agenda.reservar(solicitud);
        return ResponseEntity.created(URI.create("/api/v1/citas/" + cita.id())).body(cita);
    }

    record Confirmacion(String estado) {}

    @PostMapping("/citas/{id}/confirmacion/reenviar")
    ResponseEntity<Confirmacion> reenviarConfirmacion(@PathVariable("id") @Positive long id) {
        agenda.reenviarConfirmacion(id);
        return ResponseEntity.accepted().cacheControl(CacheControl.noStore()).body(new Confirmacion("ENCOLADA"));
    }

    @GetMapping("/citas/{id}")
    Cita porId(@PathVariable("id") @Positive long id) {
        return agenda.porId(id);
    }

    @GetMapping("/citas/paciente/{pacienteId}")
    List<Cita> porPaciente(@PathVariable("pacienteId") @Positive long pacienteId) {
        return agenda.porPaciente(pacienteId);
    }

    @PutMapping("/citas/{id}")
    Cita reprogramar(@PathVariable("id") @Positive long id, @RequestBody @Valid Turno turno) {
        return agenda.reprogramar(id, turno);
    }

    @DeleteMapping("/citas/{id}")
    ResponseEntity<Void> cancelar(@PathVariable("id") @Positive long id) {
        agenda.cancelar(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/citas/{id}/inasistencia")
    ResponseEntity<Void> registrarInasistencia(@PathVariable("id") @Positive long id) {
        agenda.registrarInasistencia(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/encuestas/satisfaccion")
    ResponseEntity<Void> registrarSatisfaccion(@RequestBody @Valid NuevaCalificacion solicitud) {
        agenda.registrarSatisfaccion(solicitud.token(), solicitud.calificacion().intValueExact());
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }
}
