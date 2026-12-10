package pe.edu.solidaridad.pacientes;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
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

    @PostMapping
    ResponseEntity<PacienteRespuesta> registrar(@Valid @RequestBody NuevoPaciente solicitud) {
        PacienteRespuesta paciente = pacientes.registrar(solicitud);
        URI ubicacion = URI.create("/api/v1/pacientes/" + paciente.id());
        return ResponseEntity.created(ubicacion).body(paciente);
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
