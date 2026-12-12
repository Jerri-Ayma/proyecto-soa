package pe.edu.solidaridad.citas;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
class SincronizacionBpm {
    private final ProcesosAtencion procesos;

    SincronizacionBpm(ProcesosAtencion procesos) {
        this.procesos = procesos;
    }

    @Scheduled(fixedDelay = 1000)
    void procesarEventos() {
        for (int numero = 0; numero < 20; numero++) {
            if (!procesos.aplicarSiguiente()) return;
        }
    }
}
