package pe.edu.solidaridad.autenticacion;

import java.util.List;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class UsuariosService {

    static final String FORMATO_USUARIO = "[A-Za-z0-9][A-Za-z0-9._-]{2,39}";
    private final UsuariosRepository usuarios;
    private final PasswordEncoder claves;
    private final Sesiones sesiones;
    private final String hashDeComparacion;

    UsuariosService(UsuariosRepository usuarios, PasswordEncoder claves, Sesiones sesiones) {
        this.sesiones = sesiones;
        this.usuarios = usuarios;
        this.claves = claves;
        hashDeComparacion = claves.encode("comparacion-sin-cuenta");
    }

    Rol autenticar(String usuario, String clave) {
        var credencial = usuarios.credencial(normalizar(usuario));
        String hash = credencial.map(UsuariosRepository.Credencial::claveHash).orElse(hashDeComparacion);
        boolean coincide = claves.matches(clave, hash);
        if (!coincide || credencial.isEmpty() || !credencial.get().activo()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciales inválidas.");
        }
        return Rol.valueOf(credencial.get().rol());
    }

    List<Usuario> listar() {
        return usuarios.listar();
    }

    Usuario perfil(String usuario) {
        return usuarios.perfilActivo(usuario)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Cuenta inactiva."));
    }

    Usuario porId(long id) {
        return usuarios.porId(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado."));
    }

    Usuario crear(String usuario, String clave, Rol rol) {
        try {
            return usuarios.crear(normalizar(usuario), claves.encode(clave), rol);
        } catch (DuplicateKeyException error) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El nombre de usuario ya existe.");
        }
    }

    @Transactional
    public Usuario cambiarEstado(long id, boolean activo) {
        usuarios.serializarCambiosDeEstado();
        Usuario usuario = usuarios.cambiarEstado(id, activo)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado."));
        if (!activo && usuario.rol() == Rol.ADMIN && !usuarios.hayAdministrador()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Debe quedar al menos un administrador activo.");
        }
        if (!activo) sesiones.cerrarTodas(usuario.usuario());
        return usuario;
    }

    @Transactional
    public void inicializarAdministrador(String usuario, String clave) {
        usuarios.serializarCambiosDeEstado();
        if (usuarios.hayAdministrador()) {
            return;
        }
        if (!usuario.matches(FORMATO_USUARIO) || clave.isBlank() || clave.length() < 12 || clave.length() > 128) {
            throw new IllegalStateException(
                    "Configura AUTH_ADMIN_USERNAME y AUTH_ADMIN_PASSWORD (de 12 a 128 caracteres) para el primer arranque.");
        }
        crear(usuario, clave, Rol.ADMIN);
    }

    static String normalizar(String usuario) {
        return usuario.toLowerCase(Locale.ROOT);
    }
}

@org.springframework.context.annotation.Configuration
class AdministradorInicial {

    @Bean
    ApplicationRunner iniciarAdministrador(UsuariosService usuarios,
            @Value("${autenticacion.administrador}") String usuario,
            @Value("${autenticacion.clave-inicial}") String clave) {
        return args -> usuarios.inicializarAdministrador(usuario, clave);
    }
}
