package pe.edu.solidaridad.caja;

import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ConfirmacionAnulacionController {

    private final CajaRepository caja;

    ConfirmacionAnulacionController(CajaRepository caja) {
        this.caja = caja;
    }

    @PostMapping("/interno/bpm/anulaciones/{evento}")
    ResponseEntity<Void> confirmar(@PathVariable("evento") long evento,
            @RequestHeader(name = "X-Confirmacion-Bpm", required = false) UUID clave) {
        if (clave == null || !caja.confirmaAnulacion(evento, clave)) {
            return ResponseEntity.status(401).cacheControl(CacheControl.noStore()).build();
        }
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }
}
