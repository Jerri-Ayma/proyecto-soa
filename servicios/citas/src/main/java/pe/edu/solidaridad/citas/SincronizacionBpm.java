package pe.edu.solidaridad.citas;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
class SincronizacionBpm {
    private final ProcesosAtencion procesos;
    private final ProcesosRegistro registros;
    private final ProcesosFacturacion facturacion;

    SincronizacionBpm(ProcesosAtencion procesos, ProcesosRegistro registros, ProcesosFacturacion facturacion) {
        this.procesos = procesos;
        this.registros = registros;
        this.facturacion = facturacion;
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

    @Scheduled(fixedDelay = 1000)
    void procesarFacturacion() {
        for (int numero = 0; numero < 20; numero++) {
            if (!facturacion.aplicarSiguiente()) return;
        }
    }
}
