package pe.edu.solidaridad.pacientes;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
class AuditoriaPacientes {

    enum Accion { CREADO, EDITADO, ELIMINADO, DESACTIVADO }

    private final JdbcTemplate jdbc;

    AuditoriaPacientes(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    void registrar(long id, Accion accion, String usuario) {
        jdbc.update("""
                INSERT INTO public.pacientes_auditoria (paciente_id, accion, usuario)
                VALUES (?, ?, ?)
                """, id, accion.name(), usuario);
    }
}
