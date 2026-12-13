package pe.edu.solidaridad.autenticacion;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class Sesiones {

    record Respuesta(String accessToken, String refreshToken, String tokenType, long expiresIn, Rol rol) {}
    private record Sesion(UUID id, String usuario, String rol) {}

    private static final Duration VIGENCIA = Duration.ofHours(8);
    private final SecureRandom aleatorio = new SecureRandom();
    private final JdbcClient jdbc;
    private final Tokens tokens;

    Sesiones(JdbcClient jdbc, Tokens tokens) {
        this.jdbc = jdbc;
        this.tokens = tokens;
    }

    @Transactional
    public Respuesta iniciar(String usuario, Rol rol) {
        UUID id = UUID.randomUUID();
        String renovacion = generar();
        jdbc.sql("DELETE FROM autenticacion.sesiones WHERE vence_en <= CURRENT_TIMESTAMP").update();
        int creadas = jdbc.sql("""
                INSERT INTO autenticacion.sesiones (id, usuario, renovacion_hash, vence_en)
                SELECT :id, usuario, :hash, :vence FROM autenticacion.usuarios
                WHERE usuario = :usuario AND activo FOR SHARE
                """)
                .param("id", id).param("usuario", usuario).param("hash", hash(renovacion))
                .param("vence", OffsetDateTime.now().plus(VIGENCIA)).update();
        if (creadas == 0) throw rechazada();
        return responder(id, usuario, rol, renovacion);
    }

    @Transactional
    public Respuesta renovar(String renovacion) {
        String siguiente = generar();
        Sesion sesion = jdbc.sql("""
                UPDATE autenticacion.sesiones AS s SET renovacion_hash = :siguiente
                FROM autenticacion.usuarios AS u
                WHERE s.usuario = u.usuario AND u.activo AND s.vence_en > CURRENT_TIMESTAMP
                  AND s.renovacion_hash = :actual
                RETURNING s.id, s.usuario, u.rol
                """)
                .param("actual", hash(renovacion)).param("siguiente", hash(siguiente))
                .query((rs, fila) -> new Sesion(rs.getObject("id", UUID.class), rs.getString("usuario"), rs.getString("rol")))
                .optional().orElseThrow(Sesiones::rechazada);
        return responder(sesion.id(), sesion.usuario(), Rol.valueOf(sesion.rol()), siguiente);
    }

    void cerrar(String id, String usuario) {
        if (id == null) return;
        jdbc.sql("DELETE FROM autenticacion.sesiones WHERE id = :id AND usuario = :usuario")
                .param("id", UUID.fromString(id)).param("usuario", usuario).update();
    }

    void cerrarTodas(String usuario) {
        jdbc.sql("DELETE FROM autenticacion.sesiones WHERE usuario = :usuario").param("usuario", usuario).update();
    }

    private Respuesta responder(UUID id, String usuario, Rol rol, String renovacion) {
        return new Respuesta(tokens.emitir(usuario, rol, id), renovacion, "Bearer", Tokens.VIGENCIA.toSeconds(), rol);
    }

    private String generar() {
        byte[] datos = new byte[32];
        aleatorio.nextBytes(datos);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(datos);
    }

    private static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException(error);
        }
    }

    private static ResponseStatusException rechazada() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "La sesión no se puede renovar.");
    }
}
