package pe.edu.solidaridad.clinica;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/historias")
class HistoriaController {

    record Historia(long pacienteId, List<Consulta> consultas) {
    }

    private final HistoriaService historias;

    HistoriaController(HistoriaService historias) {
        this.historias = historias;
    }

    @GetMapping("/consultas/buscar")
    ResponseEntity<BusquedaConsultas> buscar(
            @RequestParam(name = "dni", defaultValue = "") String dni,
            @RequestParam(name = "nombre", defaultValue = "") String nombre,
            @RequestParam(name = "fecha", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(name = "pagina", defaultValue = "1") @Positive int pagina) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(historias.buscar(dni.strip(), nombre.strip(), fecha, pagina));
    }

    @GetMapping("/paciente/{pacienteId}")
    ResponseEntity<Historia> historia(@PathVariable("pacienteId") @Positive long pacienteId,
            @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new Historia(pacienteId, historias.historia(pacienteId, jwt.getSubject())));
    }

    @GetMapping("/paciente/{pacienteId}/consultas/{consultaId}")
    ResponseEntity<Consulta> consulta(@PathVariable("pacienteId") @Positive long pacienteId,
            @PathVariable("consultaId") @Positive long consultaId, @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(historias.detalle(pacienteId, consultaId, jwt.getSubject()));
    }

    @PostMapping("/paciente/{pacienteId}/consultas")
    ResponseEntity<Consulta> registrar(@PathVariable("pacienteId") @Positive long pacienteId,
            @AuthenticationPrincipal Jwt jwt, @RequestBody @Valid NuevaConsulta solicitud) {
        Consulta consulta = historias.registrar(pacienteId, jwt.getSubject(), solicitud);
        URI ruta = URI.create("/api/v1/historias/paciente/" + pacienteId + "/consultas/" + consulta.id());
        return ResponseEntity.created(ruta).cacheControl(CacheControl.noStore()).body(consulta);
    }
}
