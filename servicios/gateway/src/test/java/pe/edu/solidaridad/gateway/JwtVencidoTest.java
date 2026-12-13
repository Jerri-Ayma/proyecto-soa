package pe.edu.solidaridad.gateway;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.server.servlet.context.ServletWebServerApplicationContext;

class JwtVencidoTest {

    @Test
    void elGatewayRechazaUnJwtVencidoFirmadoPorElMismoEmisor() throws Exception {
        var firma = new RSAKeyGenerator(2048).keyID("emisor-local-de-prueba").generate();
        var peticiones = new AtomicInteger();
        var servicio = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        String emisor = "http://127.0.0.1:" + servicio.getAddress().getPort();
        servicio.createContext("/.well-known/jwks.json",
                intercambio -> responder(intercambio, new JWKSet(firma.toPublicJWK()).toString()));
        servicio.createContext("/api/v1/pacientes/123", intercambio -> {
            peticiones.incrementAndGet();
            responder(intercambio, "{}");
        });
        servicio.start();
        try (var contexto = (ServletWebServerApplicationContext) new SpringApplicationBuilder(GatewayApplication.class)
                .run("--server.port=0", "--AUTH_ISSUER=" + emisor,
                        "--AUTH_JWKS=" + emisor + "/.well-known/jwks.json",
                        "--AUTH_URL=" + emisor, "--PACIENTES_URL=" + emisor, "--CITAS_URL=" + emisor,
                        "--CLINICA_URL=" + emisor, "--FARMACIA_URL=" + emisor, "--CAJA_URL=" + emisor,
                        "--NOTIFICACIONES_URL=" + emisor)) {
            URI ruta = URI.create("http://127.0.0.1:" + contexto.getWebServer().getPort()
                    + "/api/v1/pacientes/123");
            var cliente = HttpClient.newHttpClient();
            var encabezado = new JWSHeader.Builder(JWSAlgorithm.RS256)
                    .type(JOSEObjectType.JWT).keyID(firma.getKeyID()).build();
            var firmante = new RSASSASigner(firma);
            Instant ahora = Instant.now();
            var renovado = jwt(encabezado, firmante, emisor, ahora, ahora.plusSeconds(300));
            // Supera la tolerancia de reloj prevista para la validación del JWT.
            var vencido = jwt(encabezado, firmante, emisor, ahora, ahora.minusSeconds(300));

            assertEquals(200, consultar(cliente, ruta, renovado));
            assertEquals(401, consultar(cliente, ruta, vencido));
            assertEquals(1, peticiones.get(), "El Gateway debe detener el JWT vencido antes de llegar a Pacientes");
        } finally {
            servicio.stop(0);
        }
    }

    private static String jwt(JWSHeader encabezado, RSASSASigner firmante, String emisor, Instant ahora, Instant vence)
            throws Exception {
        var token = new SignedJWT(encabezado, new JWTClaimsSet.Builder()
                .issuer(emisor).audience("solidaridad-api").subject("recepcion.prueba").claim("scope", "recepcion")
                .issueTime(Date.from(ahora.minusSeconds(600))).expirationTime(Date.from(vence)).build());
        token.sign(firmante);
        return token.serialize();
    }

    private static int consultar(HttpClient cliente, URI ruta, String jwt) throws Exception {
        var solicitud = HttpRequest.newBuilder(ruta).timeout(Duration.ofSeconds(8))
                .header("Authorization", "Bearer " + jwt).build();
        return cliente.send(solicitud, HttpResponse.BodyHandlers.discarding()).statusCode();
    }

    private static void responder(HttpExchange intercambio, String json) throws IOException {
        try (intercambio) {
            byte[] datos = json.getBytes(StandardCharsets.UTF_8);
            intercambio.getResponseHeaders().set("Content-Type", "application/json");
            intercambio.sendResponseHeaders(200, datos.length);
            intercambio.getResponseBody().write(datos);
        }
    }
}
