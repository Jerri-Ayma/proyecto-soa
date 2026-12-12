package pe.edu.solidaridad.gateway;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration
@EnableScheduling
class EstadoServicios {
    enum Estado { DISPONIBLE, DEGRADADO, SIN_RESPUESTA, PENDIENTE }
    record Sonda(Estado estado, Integer codigoHttp, Double latenciaMs, Instant comprobadaEn) {}
    record Verificacion(ServicioGateway servicio, Sonda sonda) {}
    private record Destino(ServicioGateway servicio, HttpRequest peticion) {}

    private final HttpClient cliente = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(2)).followRedirects(HttpClient.Redirect.NEVER).build();
    private final List<Destino> destinos;
    private volatile List<Verificacion> comprobaciones;

    EstadoServicios(Environment entorno) {
        destinos = Arrays.stream(ServicioGateway.values()).filter(s -> s.rutaPrueba != null).map(servicio -> {
            String propiedad = "servicios." + servicio.name().toLowerCase(Locale.ROOT);
            URI base = URI.create(entorno.getRequiredProperty(propiedad));
            var peticion = HttpRequest.newBuilder(base.resolve(servicio.rutaPrueba)).timeout(Duration.ofSeconds(2)).GET().build();
            return new Destino(servicio, peticion);
        }).toList();
        comprobaciones = destinos.stream().map(destino -> new Verificacion(destino.servicio(),
                new Sonda(Estado.PENDIENTE, null, null, null))).toList();
    }

    List<Verificacion> consultar() {
        return comprobaciones;
    }

    @Scheduled(fixedDelay = 5000)
    void comprobar() {
        var sondas = destinos.stream().map(this::probar).toList();
        comprobaciones = sondas.stream().map(CompletableFuture::join).toList();
    }

    private CompletableFuture<Verificacion> probar(Destino destino) {
        long inicio = System.nanoTime();
        return cliente.sendAsync(destino.peticion(), HttpResponse.BodyHandlers.discarding())
                .handle((respuesta, error) -> {
                    Instant ahora = Instant.now();
                    if (error != null) {
                        return new Verificacion(destino.servicio(), new Sonda(Estado.SIN_RESPUESTA, null, null, ahora));
                    }
                    int codigo = respuesta.statusCode();
                    Estado estado = (codigo >= 200 && codigo < 300) || codigo == 401 || codigo == 403
                            ? Estado.DISPONIBLE : Estado.DEGRADADO;
                    return new Verificacion(destino.servicio(), new Sonda(estado, codigo,
                            (System.nanoTime() - inicio) / 1_000_000.0, ahora));
                });
    }
}
