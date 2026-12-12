package pe.edu.solidaridad.gateway;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class MonitoreoController {
    record Servicio(String nombre, EstadoServicios.Sonda sonda, MedicionesGateway.Trafico trafico) {}
    record Resumen(Instant fecha, int ventanaSegundos, MedicionesGateway.Trafico trafico,
                   List<Servicio> servicios, MedicionesGateway.Alerta alerta,
                   List<MedicionesGateway.Rechazo> rechazos) {}

    private final EstadoServicios estado;
    private final MedicionesGateway mediciones;

    MonitoreoController(EstadoServicios estado, MedicionesGateway mediciones) {
        this.estado = estado;
        this.mediciones = mediciones;
    }

    @GetMapping("/api/v1/monitoreo")
    ResponseEntity<Resumen> consultar() {
        Instant ahora = Instant.now();
        var ventana = mediciones.consultar(ahora);
        var servicios = new ArrayList<Servicio>();
        servicios.add(new Servicio(ServicioGateway.GATEWAY.nombre,
                new EstadoServicios.Sonda(EstadoServicios.Estado.DISPONIBLE, null, null, ahora),
                ventana.trafico().get(ServicioGateway.GATEWAY)));
        for (var comprobacion : estado.consultar()) {
            servicios.add(new Servicio(comprobacion.servicio().nombre, comprobacion.sonda(),
                    ventana.trafico().get(comprobacion.servicio())));
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new Resumen(ahora,
                MedicionesGateway.VENTANA_SEGUNDOS, ventana.total(), servicios, ventana.alerta(), ventana.rechazos()));
    }
}
