package pe.edu.solidaridad.clinica;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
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
@RequestMapping("/api/v1/historias/paciente/{pacienteId}/consultas/{consultaId}/derivaciones")
class DerivacionesController {

    record Solicitud(@Positive long especialidadId, @NotBlank @Size(max = 500) String motivo) {}

    private final Derivaciones derivaciones;

    DerivacionesController(Derivaciones derivaciones) {
        this.derivaciones = derivaciones;
    }

    @GetMapping
    ResponseEntity<List<Derivaciones.Ficha>> listar(@PathVariable("pacienteId") @Positive long pacienteId,
            @PathVariable("consultaId") @Positive long consultaId, @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(derivaciones.listar(pacienteId, consultaId, jwt.getSubject()));
    }

    @PostMapping
    ResponseEntity<Derivaciones.Ficha> crear(@PathVariable("pacienteId") @Positive long pacienteId,
            @PathVariable("consultaId") @Positive long consultaId, @RequestBody @Valid Solicitud datos,
            @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.status(201).cacheControl(CacheControl.noStore())
                .body(derivaciones.crear(pacienteId, consultaId, datos.especialidadId(), datos.motivo(), jwt.getSubject()));
    }
}
