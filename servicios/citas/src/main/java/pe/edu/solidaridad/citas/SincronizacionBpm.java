package pe.edu.solidaridad.citas;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
class SincronizacionBpm {
    private final ProcesosAtencion procesos;
    private final ProcesosRegistro registros;

    SincronizacionBpm(ProcesosAtencion procesos, ProcesosRegistro registros) {
        this.procesos = procesos;
        this.registros = registros;
    }

    @Scheduled(fixedDelay = 1000)
    void procesarEventos() {
        for (int numero = 0; numero < 20; numero++) {
            if (!procesos.aplicarSiguiente()) return;
        }
    }

    @Scheduled(fixedDelay = 1000)
    void procesarRegistros() {
        for (int numero = 0; numero < 20; numero++) {
            if (!registros.aplicarSiguiente()) return;
        }
    }
}
