package pe.edu.solidaridad.clinica;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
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
@RequestMapping("/api/v1")
class ExamenController {

    private static final String EXAMENES_CONSULTA = "/historias/paciente/{pacienteId}/consultas/{consultaId}/examenes";

    record NuevaSolicitud(@NotBlank @Size(max = 150) String nombre) {}
    record NuevoResultado(@NotBlank @Size(max = 4000) String resultado) {}

    private final ExamenService examenes;

    ExamenController(ExamenService examenes) {
        this.examenes = examenes;
    }

    @GetMapping(EXAMENES_CONSULTA)
    ResponseEntity<List<Examen>> porConsulta(@PathVariable("pacienteId") @Positive long pacienteId,
            @PathVariable("consultaId") @Positive long consultaId, @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(examenes.porConsulta(pacienteId, consultaId, jwt.getSubject()));
    }

    @PostMapping(EXAMENES_CONSULTA)
    ResponseEntity<Examen> solicitar(@PathVariable("pacienteId") @Positive long pacienteId,
            @PathVariable("consultaId") @Positive long consultaId, @AuthenticationPrincipal Jwt jwt,
            @RequestBody @Valid NuevaSolicitud datos) {
        return ResponseEntity.status(HttpStatus.CREATED).cacheControl(CacheControl.noStore())
                .body(examenes.solicitar(pacienteId, consultaId, datos.nombre(), jwt.getSubject()));
    }

    @GetMapping("/laboratorio/examenes")
    ResponseEntity<List<ExamenRepository.Pendiente>> pendientes() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(examenes.pendientes());
    }

    @PostMapping("/laboratorio/examenes/{id}/resultado")
    ResponseEntity<Examen> registrarResultado(@PathVariable("id") @Positive long id,
            @AuthenticationPrincipal Jwt jwt, @RequestBody @Valid NuevoResultado datos) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(examenes.registrarResultado(id, datos.resultado(), jwt.getSubject()));
    }
}
