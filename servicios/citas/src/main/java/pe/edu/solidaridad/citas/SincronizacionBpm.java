package pe.edu.solidaridad.citas;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
class SincronizacionBpm {
    private static final Logger LOG = LoggerFactory.getLogger(SincronizacionBpm.class);
    private final FlujoEventos eventos;
    private final ProcesosAtencion procesos;
    private final ProcesosRegistro registros;
    private final ProcesosFacturacion facturacion;

    SincronizacionBpm(ProcesosAtencion procesos, ProcesosRegistro registros, ProcesosFacturacion facturacion,
            FlujoEventos eventos) {
        this.eventos = eventos;
        this.procesos = procesos;
        this.registros = registros;
        this.facturacion = facturacion;
    }

    @Scheduled(fixedDelay = 1000)
    void procesarEventos() {
        for (int numero = 0; numero < 20; numero++) {
            try {
                if (!procesos.aplicarSiguiente()) return;
            } catch (CompensarPago.ConfirmacionPendiente error) {
                eventos.diferir(error.eventoId());
                LOG.warn("Caja todavía no confirma el evento BPM {}. Se volverá a intentar.", error.eventoId());
            }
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
