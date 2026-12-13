package pe.edu.solidaridad.citas;

import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.JavaDelegate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component("prepararConfirmacion")
class PrepararConfirmacion implements JavaDelegate {

    private final JdbcClient jdbc;

    PrepararConfirmacion(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void execute(DelegateExecution ejecucion) {
        jdbc.sql("""
                UPDATE notificaciones.mensajes SET habilitada = TRUE
                WHERE canal = 'CORREO' AND tipo = 'REGISTRO_PACIENTE' AND referencia_id = :id
                  AND publicado_en IS NULL AND NOT habilitada
                """)
                .param("id", ejecucion.getVariable("pacienteId")).update();
    }
}
