package pe.edu.solidaridad.clinica;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class ExamenRepository {

    record Pendiente(long id, String nombre, String paciente, String dni, OffsetDateTime solicitadoEn) {}

    private final JdbcClient jdbc;

    ExamenRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    List<Examen> porConsulta(long consultaId) {
        return jdbc.sql("""
                SELECT id, nombre, solicitado_por, solicitado_en, resultado, registrado_por, registrado_en
                FROM clinica.examenes WHERE consulta_id = :consultaId ORDER BY id
                """).param("consultaId", consultaId).query(Examen.class).list();
    }

    Examen solicitar(long consultaId, String nombre, String medico) {
        return jdbc.sql("""
                INSERT INTO clinica.examenes (consulta_id, nombre, solicitado_por)
                VALUES (:consultaId, :nombre, :medico)
                RETURNING id, nombre, solicitado_por, solicitado_en, resultado, registrado_por, registrado_en
                """).param("consultaId", consultaId).param("nombre", nombre).param("medico", medico)
                .query(Examen.class).single();
    }

    List<Pendiente> pendientes() {
        return jdbc.sql("""
                SELECT e.id, e.nombre, p.nombres || ' ' || p.apellidos AS paciente, p.dni, e.solicitado_en
                FROM clinica.examenes e
                JOIN clinica.consultas c ON c.id = e.consulta_id
                JOIN public.pacientes p ON p.id = c.paciente_id
                WHERE e.resultado IS NULL ORDER BY e.id
                """).query(Pendiente.class).list();
    }

    Optional<Examen> registrarResultado(long id, String resultado, String usuario) {
        return jdbc.sql("""
                UPDATE clinica.examenes SET resultado = :resultado,
                    registrado_por = :usuario, registrado_en = CURRENT_TIMESTAMP
                WHERE id = :id AND resultado IS NULL
                RETURNING id, nombre, solicitado_por, solicitado_en, resultado, registrado_por, registrado_en
                """).param("id", id).param("resultado", resultado).param("usuario", usuario)
                .query(Examen.class).optional();
    }

    boolean existe(long id) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM clinica.examenes WHERE id = :id)")
                .param("id", id).query(Boolean.class).single();
    }
}
