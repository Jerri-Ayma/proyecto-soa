package pe.edu.solidaridad.clinica;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.net.URI;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/historias/paciente/{pacienteId}")
class HistoriaController {

    record Historia(long pacienteId, List<Consulta> consultas) {
    }

    private final HistoriaService historias;

    HistoriaController(HistoriaService historias) {
        this.historias = historias;
    }

    @GetMapping
    ResponseEntity<Historia> historia(@PathVariable("pacienteId") @Positive long pacienteId) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new Historia(pacienteId, historias.historia(pacienteId)));
    }

    @GetMapping("/consultas/{consultaId}")
    ResponseEntity<Consulta> consulta(@PathVariable("pacienteId") @Positive long pacienteId,
            @PathVariable("consultaId") @Positive long consultaId) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(historias.consulta(pacienteId, consultaId));
    }

    @PostMapping("/consultas")
    ResponseEntity<Consulta> registrar(@PathVariable("pacienteId") @Positive long pacienteId,
            @AuthenticationPrincipal Jwt jwt, @RequestBody @Valid NuevaConsulta solicitud) {
        Consulta consulta = historias.registrar(pacienteId, jwt.getSubject(), solicitud);
        URI ruta = URI.create("/api/v1/historias/paciente/" + pacienteId + "/consultas/" + consulta.id());
        return ResponseEntity.created(ruta).cacheControl(CacheControl.noStore()).body(consulta);
    }
}
