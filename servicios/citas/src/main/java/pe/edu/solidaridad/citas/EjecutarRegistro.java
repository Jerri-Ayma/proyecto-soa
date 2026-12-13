package pe.edu.solidaridad.citas;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import org.flowable.engine.delegate.DelegateExecution;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component("ejecutarRegistro")
public class EjecutarRegistro {

    static final String VARIABLE = "solicitudRegistro";

    // La referencia existe únicamente durante la ejecución síncrona del proceso.
    static final class Solicitud {
        final long pacienteId;
        final byte[] cuerpo;
        final String token;
        ResponseEntity<byte[]> respuesta;

        Solicitud(long pacienteId, byte[] cuerpo, String token) {
            this.pacienteId = pacienteId;
            this.cuerpo = cuerpo;
            this.token = token;
        }
    }

    private final RestClient pacientes;
    private final RestClient clinica;

    EjecutarRegistro(@Value("${pacientes.base-url}") String urlPacientes, @Value("${clinica.base-url}") String urlClinica) {
        var transporte = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2)).build());
        transporte.setReadTimeout(Duration.ofSeconds(5));
        pacientes = RestClient.builder().baseUrl(urlPacientes).requestFactory(transporte).build();
        clinica = RestClient.builder().baseUrl(urlClinica).requestFactory(transporte).build();
    }

    public void registrarPaciente(DelegateExecution ejecucion) {
        var solicitud = solicitud(ejecucion);
        solicitar(ejecucion, solicitud, pacientes.post().uri("/api/v1/pacientes"));
    }

    public void registrarConsulta(DelegateExecution ejecucion) {
        var solicitud = solicitud(ejecucion);
        ejecucion.setVariable("pacienteId", solicitud.pacienteId);
        solicitar(ejecucion, solicitud, clinica.post().uri(
                "/api/v1/historias/paciente/{pacienteId}/consultas", solicitud.pacienteId));
    }

    private static Solicitud solicitud(DelegateExecution ejecucion) {
        return (Solicitud) ejecucion.getTransientVariable(VARIABLE);
    }

    private void solicitar(DelegateExecution ejecucion, Solicitud solicitud, RestClient.RequestBodySpec peticion) {
        try {
            solicitud.respuesta = peticion.headers(headers -> headers.setBearerAuth(solicitud.token))
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON, MediaType.APPLICATION_PROBLEM_JSON)
                    .body(solicitud.cuerpo)
                    .exchange((enviada, recibida) -> {
                        var resultado = ResponseEntity.status(recibida.getStatusCode()).cacheControl(CacheControl.noStore());
                        MediaType tipo = recibida.getHeaders().getContentType();
                        if (tipo != null) resultado.contentType(tipo);
                        URI ubicacion = recibida.getHeaders().getLocation();
                        if (ubicacion != null) resultado.location(ubicacion);
                        return resultado.body(recibida.getBody().readAllBytes());
                    });
        } catch (RestClientException error) {
            // Una solicitud que perdió la respuesta puede haberse confirmado. No se repite el POST.
            ejecucion.setVariable("estadoHttp", HttpStatus.SERVICE_UNAVAILABLE.value());
            return;
        }
        ejecucion.setVariable("estadoHttp", solicitud.respuesta.getStatusCode().value());
        URI ubicacion = solicitud.respuesta.getHeaders().getLocation();
        if (solicitud.respuesta.getStatusCode().value() == 201 && ubicacion != null) {
            String ruta = ubicacion.getPath();
            ejecucion.setVariable("recursoId", Long.parseLong(ruta.substring(ruta.lastIndexOf('/') + 1)));
        }
    }
}
