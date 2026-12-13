package pe.edu.solidaridad.clinica;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.net.URI;
import java.util.List;
import pe.edu.solidaridad.clinica.Receta.Medicamento;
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
class RecetaController {

    record NuevaReceta(@NotNull @Size(min = 1, max = 20) List<@NotNull @Valid Medicamento> medicamentos) {
    }

    record Resultado(Receta receta) {
    }

    private final RecetaService recetas;

    RecetaController(RecetaService recetas) {
        this.recetas = recetas;
    }

    @GetMapping("/recetas")
    ResponseEntity<List<Receta>> porPaciente(@PathVariable("pacienteId") @Positive long pacienteId,
            @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(recetas.porPaciente(pacienteId, jwt.getSubject()));
    }

    @GetMapping("/consultas/{consultaId}/receta")
    ResponseEntity<Resultado> consultar(@PathVariable("pacienteId") @Positive long pacienteId,
            @PathVariable("consultaId") @Positive long consultaId, @AuthenticationPrincipal Jwt jwt) {
        var resultado = new Resultado(recetas.consultar(pacienteId, consultaId, jwt.getSubject()).orElse(null));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(resultado);
    }

    @PostMapping("/consultas/{consultaId}/receta")
    ResponseEntity<Receta> emitir(@PathVariable("pacienteId") @Positive long pacienteId,
            @PathVariable("consultaId") @Positive long consultaId, @AuthenticationPrincipal Jwt jwt,
            @RequestBody @Valid NuevaReceta solicitud) {
        Receta receta = recetas.emitir(pacienteId, consultaId, jwt.getSubject(), solicitud.medicamentos());
        URI ruta = URI.create("/api/v1/historias/paciente/" + pacienteId + "/consultas/" + consultaId + "/receta");
        return ResponseEntity.created(ruta).cacheControl(CacheControl.noStore()).body(receta);
    }
}
