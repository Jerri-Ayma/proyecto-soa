package pe.edu.solidaridad.citas;

import java.net.http.HttpClient;
import java.time.Duration;
import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.JavaDelegate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component("compensarPago")
class CompensarPago implements JavaDelegate {

    static class ConfirmacionPendiente extends RuntimeException {
        private final long eventoId;

        ConfirmacionPendiente(long eventoId, RestClientException causa) {
            super("Caja no confirmó la anulación del evento " + eventoId, causa);
            this.eventoId = eventoId;
        }

        long eventoId() {
            return eventoId;
        }
    }

    private final FlujoEventos eventos;
    private final RestClient caja;

    CompensarPago(FlujoEventos eventos, @Value("${caja.base-url}") String urlCaja) {
        this.eventos = eventos;
        var transporte = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2)).build());
        transporte.setReadTimeout(Duration.ofSeconds(3));
        caja = RestClient.builder().baseUrl(urlCaja).requestFactory(transporte).build();
    }

    @Override
    public void execute(DelegateExecution ejecucion) {
        long id = ((Number) ejecucion.getVariable("eventoAnulacion")).longValue();
        aplicar(eventos.porId(id));
        ejecucion.removeVariable("eventoAnulacion");
    }

    void aplicar(FlujoEventos.Evento evento) {
        // La migración anterior ya compensaba el pago en la transacción de Caja.
        if (evento.anulacionId() == null) return;
        try {
            var respuesta = caja.post().uri("/interno/bpm/anulaciones/{id}", evento.id())
                    .header("X-Confirmacion-Bpm", evento.claveConfirmacion().toString())
                    .retrieve().toBodilessEntity();
            if (respuesta.getStatusCode().value() != 204) throw new RestClientException("Confirmación inesperada.");
        } catch (RestClientException error) {
            throw new ConfirmacionPendiente(evento.id(), error);
        }
        eventos.compensar(evento);
    }
}
