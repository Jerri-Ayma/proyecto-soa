package pe.edu.solidaridad.citas;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@Component
class PacienteClient {

    private final RestClient cliente;

    PacienteClient(@Value("${pacientes.base-url}") String baseUrl) {
        var http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2))
                .build();
        var transporte = new JdkClientHttpRequestFactory(http);
        transporte.setReadTimeout(Duration.ofSeconds(3));
        cliente = RestClient.builder().baseUrl(baseUrl).requestFactory(transporte).build();
    }

    void verificarExistencia(long pacienteId) {
        var autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (!(autenticacion instanceof JwtAuthenticationToken jwt)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Se requiere un token de acceso.");
        }
        try {
            cliente.get().uri("/api/v1/pacientes/{id}", pacienteId)
                    .headers(headers -> headers.setBearerAuth(jwt.getToken().getTokenValue()))
                    .retrieve().toBodilessEntity();
        } catch (HttpClientErrorException.NotFound error) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Paciente no encontrado.");
        } catch (RestClientException error) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE, "El servicio de pacientes no está disponible.");
        }
    }
}
