package pe.edu.solidaridad.autenticacion;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import java.security.GeneralSecurityException;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Component;

@Component
class Tokens {

    static final String AUDIENCIA = "solidaridad-api";
    static final Duration VIGENCIA = Duration.ofMinutes(15);
    private final String emisor;
    private final RSAKey clave;
    private final NimbusJwtEncoder encoder;

    Tokens(@Value("${autenticacion.emisor}") String emisor) throws GeneralSecurityException {
        this.emisor = emisor;
        var generador = KeyPairGenerator.getInstance("RSA");
        generador.initialize(2048);
        var par = generador.generateKeyPair();
        clave = new RSAKey.Builder((RSAPublicKey) par.getPublic())
                .privateKey((RSAPrivateKey) par.getPrivate())
                .keyUse(KeyUse.SIGNATURE)
                .algorithm(JWSAlgorithm.RS256)
                .keyID(UUID.randomUUID().toString())
                .build();
        encoder = new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(clave)));
    }

    String emitir(String usuario, Rol rol, UUID sesion) {
        Instant ahora = Instant.now();
        var datos = JwtClaimsSet.builder()
                .issuer(emisor)
                .id(UUID.randomUUID().toString())
                .subject(usuario)
                .claim("sid", sesion.toString())
                .audience(List.of(AUDIENCIA))
                .issuedAt(ahora)
                .expiresAt(ahora.plus(VIGENCIA))
                .claim("scope", rol.name().toLowerCase(Locale.ROOT))
                .build();
        var encabezado = JwsHeader.with(SignatureAlgorithm.RS256).keyId(clave.getKeyID()).build();
        return encoder.encode(JwtEncoderParameters.from(encabezado, datos)).getTokenValue();
    }

    RSAPublicKey clavePublica() throws com.nimbusds.jose.JOSEException {
        return clave.toRSAPublicKey();
    }

    Map<String, Object> clavesPublicas() {
        return new JWKSet(clave.toPublicJWK()).toJSONObject();
    }
}
