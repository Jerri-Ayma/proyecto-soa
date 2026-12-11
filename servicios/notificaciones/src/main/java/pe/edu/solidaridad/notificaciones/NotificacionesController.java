package pe.edu.solidaridad.notificaciones;

import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/notificaciones")
class NotificacionesController {

    private final Bandeja bandeja;

    NotificacionesController(Bandeja bandeja) {
        this.bandeja = bandeja;
    }

    @GetMapping("/correos")
    ResponseEntity<List<Bandeja.Mensaje>> correos() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(bandeja.ultimos(Bandeja.Canal.CORREO));
    }

    @GetMapping("/farmacia")
    ResponseEntity<List<Bandeja.Mensaje>> farmacia() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(bandeja.ultimos(Bandeja.Canal.FARMACIA));
    }
}
