package pe.edu.solidaridad.clinica;

import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class Derivaciones {

    record Ficha(long id, long especialidadId, String especialidad, String motivo, String medico,
                 OffsetDateTime registradaEn) {}

    private final JdbcClient jdbc;
    private final HistoriaService historias;
    private final AuditoriaClinica auditoria;

    Derivaciones(JdbcClient jdbc, HistoriaService historias, AuditoriaClinica auditoria) {
        this.jdbc = jdbc;
        this.historias = historias;
        this.auditoria = auditoria;
    }

    @Transactional
    public List<Ficha> listar(long pacienteId, long consultaId, String medico) {
        historias.consulta(pacienteId, consultaId);
        var resultado = jdbc.sql("""
                SELECT d.id, d.especialidad_id, e.nombre AS especialidad, d.motivo, d.medico, d.registrada_en
                FROM clinica.derivaciones d JOIN citas.especialidades e ON e.id = d.especialidad_id
                WHERE d.consulta_id = :consulta ORDER BY d.id
                """).param("consulta", consultaId).query(Ficha.class).list();
        auditoria.registrar(pacienteId, consultaId, AuditoriaClinica.Accion.DERIVACIONES, medico);
        return resultado;
    }

    @Transactional
    public Ficha crear(long pacienteId, long consultaId, long especialidadId, String motivo, String medico) {
        historias.consulta(pacienteId, consultaId);
        return jdbc.sql("""
                WITH nueva AS (
                    INSERT INTO clinica.derivaciones (consulta_id, especialidad_id, motivo, medico)
                    SELECT :consulta, id, :motivo, :medico FROM citas.especialidades WHERE id = :especialidad
                    RETURNING id, especialidad_id, motivo, medico, registrada_en
                )
                SELECT n.*, e.nombre AS especialidad FROM nueva n JOIN citas.especialidades e ON e.id = n.especialidad_id
                """)
                .param("consulta", consultaId).param("especialidad", especialidadId)
                .param("motivo", motivo.strip()).param("medico", medico)
                .query(Ficha.class).optional()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Especialidad no encontrada."));
    }
}
