package pe.edu.solidaridad.autenticacion;

import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class UsuariosRepository {

    record Credencial(String claveHash, String rol, boolean activo) {
    }

    private final JdbcClient jdbc;

    UsuariosRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    List<Usuario> listar() {
        return jdbc.sql("SELECT id, usuario, rol, activo FROM autenticacion.usuarios ORDER BY id")
                .query(Usuario.class).list();
    }

    Optional<Credencial> credencial(String usuario) {
        return jdbc.sql("""
                SELECT clave_hash, rol, activo FROM autenticacion.usuarios WHERE usuario = :usuario
                """).param("usuario", usuario).query(Credencial.class).optional();
    }

    Optional<Usuario> perfilActivo(String usuario) {
        return jdbc.sql("""
                SELECT id, usuario, rol, activo FROM autenticacion.usuarios WHERE usuario = :usuario AND activo
                """).param("usuario", usuario).query(Usuario.class).optional();
    }

    Optional<Usuario> porId(long id) {
        return jdbc.sql("SELECT id, usuario, rol, activo FROM autenticacion.usuarios WHERE id = :id")
                .param("id", id).query(Usuario.class).optional();
    }

    Usuario crear(String usuario, String hash, Rol rol) {
        return jdbc.sql("""
                INSERT INTO autenticacion.usuarios (usuario, clave_hash, rol)
                VALUES (:usuario, :hash, :rol)
                RETURNING id, usuario, rol, activo
                """).param("usuario", usuario).param("hash", hash).param("rol", rol.name())
                .query(Usuario.class).single();
    }

    boolean hayAdministrador() {
        return jdbc.sql("""
                SELECT EXISTS (
                    SELECT 1 FROM autenticacion.usuarios WHERE rol = 'ADMIN' AND activo
                )
                """).query(Boolean.class).single();
    }

    void serializarCambiosDeEstado() {
        jdbc.sql("LOCK TABLE autenticacion.usuarios IN SHARE ROW EXCLUSIVE MODE").update();
    }

    Optional<Usuario> cambiarEstado(long id, boolean activo) {
        return jdbc.sql("""
                UPDATE autenticacion.usuarios SET activo = :activo WHERE id = :id
                RETURNING id, usuario, rol, activo
                """).param("activo", activo).param("id", id).query(Usuario.class).optional();
    }
}
