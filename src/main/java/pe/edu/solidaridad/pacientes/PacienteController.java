package pe.edu.solidaridad.pacientes;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Positive;
import java.net.URI;
import java.security.Principal;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/pacientes")
class PacienteController {

    private final PacienteService pacientes;

    PacienteController(PacienteService pacientes) {
        this.pacientes = pacientes;
    }

    @GetMapping
    ResponseEntity<PacienteService.Pagina> listar(
            @RequestParam(value = "page", defaultValue = "0") @PositiveOrZero @Max(1000000) int pagina,
            @RequestParam(value = "size", defaultValue = "20") @Min(1) @Max(100) int tamano) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(pacientes.listar(pagina, tamano));
    }

    @PostMapping
    ResponseEntity<PacienteRespuesta> registrar(@Valid @RequestBody NuevoPaciente solicitud, Principal principal) {
        PacienteRespuesta paciente = pacientes.registrar(solicitud, principal.getName());
        URI ubicacion = URI.create("/api/v1/pacientes/" + paciente.id());
        return ResponseEntity.created(ubicacion).body(paciente);
    }

    @PutMapping("/{id}")
    PacienteRespuesta editar(@PathVariable("id") @Positive long id, @Valid @RequestBody NuevoPaciente solicitud,
            Principal principal) {
        return pacientes.editar(id, solicitud, principal.getName());
    }

    @DeleteMapping("/{id}")
    PacienteService.BajaPaciente darDeBaja(@PathVariable("id") @Positive long id, Principal principal) {
        return pacientes.darDeBaja(id, principal.getName(), true);
    }

    @PatchMapping("/{id}/baja")
    PacienteService.BajaPaciente desactivar(@PathVariable("id") @Positive long id, Principal principal) {
        return pacientes.darDeBaja(id, principal.getName(), false);
    }

    @GetMapping("/{id}")
    PacienteRespuesta buscarPorId(@PathVariable("id") @Positive long id) {
        return pacientes.buscarPorId(id);
    }

    @GetMapping("/buscar")
    PacienteRespuesta buscarPorDni(@RequestParam("dni") @Pattern(regexp = "[0-9]{8}") String dni) {
        return pacientes.buscarPorDni(dni);
    }
}
