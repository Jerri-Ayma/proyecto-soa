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
    private final ProcesosFacturacion facturacion;

    ProcesosController(ProcesosAtencion procesos, ProcesosRegistro registros, ProcesosFacturacion facturacion) {
        this.procesos = procesos;
        this.registros = registros;
        this.facturacion = facturacion;
    }

    @GetMapping("/citas/{id}")
    ResponseEntity<ProcesosAtencion.Seguimiento> consultar(@PathVariable("id") @Positive long id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(procesos.consultar(id));
    }

    @GetMapping("/pacientes/{id}")
    ResponseEntity<ProcesosRegistro.Seguimiento> registro(@PathVariable("id") @Positive long id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(registros.consultar(id));
    }

    @GetMapping("/comprobantes/{id}")
    ResponseEntity<ProcesosFacturacion.Seguimiento> facturacion(@PathVariable("id") @Positive long id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(facturacion.consultar(id));
    }
}
