package pe.edu.solidaridad.citas;

import jakarta.validation.constraints.Positive;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/procesos")
class ProcesosController {
    private final ProcesosAtencion procesos;
    private final ProcesosRegistro registros;

    ProcesosController(ProcesosAtencion procesos, ProcesosRegistro registros) {
        this.procesos = procesos;
        this.registros = registros;
    }

    @GetMapping("/citas/{id}")
    ResponseEntity<ProcesosAtencion.Seguimiento> consultar(@PathVariable("id") @Positive long id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(procesos.consultar(id));
    }

    @GetMapping("/pacientes/{id}")
    ResponseEntity<ProcesosRegistro.Seguimiento> registro(@PathVariable("id") @Positive long id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(registros.consultar(id));
    }
}
