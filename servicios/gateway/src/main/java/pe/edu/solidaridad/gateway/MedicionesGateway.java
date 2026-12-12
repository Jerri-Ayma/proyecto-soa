package pe.edu.solidaridad.gateway;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumMap;
import java.util.List;
import java.util.NavigableMap;
import java.util.TreeMap;
import org.springframework.stereotype.Component;

@Component
class MedicionesGateway {
    static final int VENTANA_SEGUNDOS = 300;
    private static final int VENTANA_ALERTA = 60;
    private static final int UMBRAL_ALERTA = 3;
    private static final int LIMITE_RECHAZOS = 20;

    record Trafico(long solicitudes, long erroresCliente, long erroresServidor, Double mediaMs, Double maxMs) {}
    record Rechazo(Instant fecha, String servicio, int codigoHttp) {}
    record Alerta(boolean activa, long rechazos, int umbral, int ventanaSegundos) {}
    record Ventana(Trafico total, EnumMap<ServicioGateway, Trafico> trafico, Alerta alerta, List<Rechazo> rechazos) {}

    private static final class Medicion {
        long solicitudes;
        long erroresCliente;
        long erroresServidor;
        long rechazos;
        long nanos;
        long maxNanos;

        void contar(int codigo, long duracion) {
            solicitudes++;
            if (codigo >= 500) erroresServidor++;
            else if (codigo >= 400) erroresCliente++;
            if (codigo == 401 || codigo == 403) rechazos++;
            nanos += duracion;
            maxNanos = Math.max(maxNanos, duracion);
        }

        void sumar(Medicion otra) {
            solicitudes += otra.solicitudes;
            erroresCliente += otra.erroresCliente;
            erroresServidor += otra.erroresServidor;
            rechazos += otra.rechazos;
            nanos += otra.nanos;
            maxNanos = Math.max(maxNanos, otra.maxNanos);
        }

        Trafico vista() {
            return new Trafico(solicitudes, erroresCliente, erroresServidor,
                    solicitudes == 0 ? null : nanos / 1_000_000.0 / solicitudes,
                    solicitudes == 0 ? null : maxNanos / 1_000_000.0);
        }
    }

    private final NavigableMap<Long, EnumMap<ServicioGateway, Medicion>> porSegundo = new TreeMap<>();
    private final Deque<Rechazo> rechazos = new ArrayDeque<>();

    synchronized void registrar(ServicioGateway servicio, int codigo, long nanos, Instant ahora) {
        limpiar(ahora);
        porSegundo.computeIfAbsent(ahora.getEpochSecond(), segundo -> new EnumMap<>(ServicioGateway.class))
                .computeIfAbsent(servicio, clave -> new Medicion()).contar(codigo, nanos);
        if (codigo == 401 || codigo == 403) {
            rechazos.addFirst(new Rechazo(ahora, servicio.nombre, codigo));
            if (rechazos.size() > LIMITE_RECHAZOS) rechazos.removeLast();
        }
    }

    synchronized Ventana consultar(Instant ahora) {
        limpiar(ahora);
        var total = new Medicion();
        var servicios = new EnumMap<ServicioGateway, Medicion>(ServicioGateway.class);
        porSegundo.values().forEach(grupos -> grupos.forEach((servicio, medicion) -> {
            total.sumar(medicion);
            servicios.computeIfAbsent(servicio, clave -> new Medicion()).sumar(medicion);
        }));
        long recientes = porSegundo.tailMap(ahora.getEpochSecond() - VENTANA_ALERTA + 1, true)
                .values().stream().flatMap(grupos -> grupos.values().stream()).mapToLong(m -> m.rechazos).sum();
        var trafico = new EnumMap<ServicioGateway, Trafico>(ServicioGateway.class);
        for (ServicioGateway servicio : ServicioGateway.values()) {
            trafico.put(servicio, servicios.getOrDefault(servicio, new Medicion()).vista());
        }
        return new Ventana(total.vista(), trafico, new Alerta(recientes >= UMBRAL_ALERTA,
                recientes, UMBRAL_ALERTA, VENTANA_ALERTA), List.copyOf(rechazos));
    }

    private void limpiar(Instant ahora) {
        porSegundo.headMap(ahora.getEpochSecond() - VENTANA_SEGUNDOS + 1, false).clear();
        rechazos.removeIf(rechazo -> rechazo.fecha().isBefore(ahora.minusSeconds(VENTANA_SEGUNDOS)));
    }
}
