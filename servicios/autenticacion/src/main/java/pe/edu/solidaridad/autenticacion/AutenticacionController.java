package pe.edu.solidaridad.autenticacion;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.net.URI;
import java.util.List;
import java.util.Map;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class AutenticacionController {

    record Credenciales(@NotNull @Pattern(regexp = UsuariosService.FORMATO_USUARIO) String usuario,
                        @NotBlank @Size(max = 128) String clave) {
    }

    record NuevoUsuario(@NotNull @Pattern(regexp = UsuariosService.FORMATO_USUARIO) String usuario,
                        @NotBlank @Size(min = 12, max = 128) String clave, @NotNull Rol rol) {
    }

    record EstadoUsuario(@NotNull Boolean activo) {
    }

    record Sesion(String accessToken, String tokenType, long expiresIn, Rol rol) {
    }

    private final UsuariosService usuarios;
    private final Tokens tokens;

    AutenticacionController(UsuariosService usuarios, Tokens tokens) {
        this.usuarios = usuarios;
        this.tokens = tokens;
    }

    @PostMapping("/api/v1/auth/login")
    ResponseEntity<Sesion> login(@RequestBody @Valid Credenciales credenciales) {
        String usuario = UsuariosService.normalizar(credenciales.usuario());
        Rol rol = usuarios.autenticar(usuario, credenciales.clave());
        var sesion = new Sesion(tokens.emitir(usuario, rol), "Bearer", Tokens.VIGENCIA.toSeconds(), rol);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(sesion);
    }

    @GetMapping("/.well-known/jwks.json")
    Map<String, Object> claves() {
        return tokens.clavesPublicas();
    }

    @GetMapping("/api/v1/usuarios")
    List<Usuario> listar() {
        return usuarios.listar();
    }

    @GetMapping("/api/v1/usuarios/{id}")
    Usuario porId(@PathVariable("id") @Positive long id) {
        return usuarios.porId(id);
    }

    @PostMapping("/api/v1/usuarios")
    ResponseEntity<Usuario> crear(@RequestBody @Valid NuevoUsuario solicitud) {
        Usuario usuario = usuarios.crear(solicitud.usuario(), solicitud.clave(), solicitud.rol());
        return ResponseEntity.created(URI.create("/api/v1/usuarios/" + usuario.id())).body(usuario);
    }

    @PatchMapping("/api/v1/usuarios/{id}/estado")
    Usuario cambiarEstado(@PathVariable("id") @Positive long id, @RequestBody @Valid EstadoUsuario estado) {
        return usuarios.cambiarEstado(id, estado.activo());
    }
}
