package pe.edu.solidaridad.citas;

import jakarta.validation.constraints.Positive;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/procesos/citas")
class ProcesosController {
    private final ProcesosAtencion procesos;

    ProcesosController(ProcesosAtencion procesos) {
        this.procesos = procesos;
    }

    @GetMapping("/{id}")
    ResponseEntity<ProcesosAtencion.Seguimiento> consultar(@PathVariable("id") @Positive long id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(procesos.consultar(id));
    }
}
