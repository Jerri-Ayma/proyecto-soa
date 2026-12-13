package pe.edu.solidaridad.clinica;

import java.sql.Types;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class AuditoriaClinica {
    enum Accion { HISTORIA, CONSULTA, RECETA, RECETAS, EXAMENES, DERIVACIONES }

    private final JdbcClient jdbc;

    AuditoriaClinica(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    void registrar(long pacienteId, Long consultaId, Accion accion, String usuario) {
        jdbc.sql("""
                INSERT INTO clinica.accesos_auditoria (paciente_id, consulta_id, accion, usuario)
                VALUES (:pacienteId, :consultaId, :accion, :usuario)
                """)
                .param("pacienteId", pacienteId)
                .param("consultaId", consultaId, Types.BIGINT)
                .param("accion", accion.name())
                .param("usuario", usuario)
                .update();
    }
}
