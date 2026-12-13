package pe.edu.solidaridad.clinica;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class RecetaRepository {

    private record Cabecera(long id, long consultaId, String medico, OffsetDateTime emitidaEn) {
        Receta receta(List<Receta.Medicamento> medicamentos) {
            return new Receta(id, consultaId, medico, emitidaEn, medicamentos);
        }
    }

    private static final RowMapper<Cabecera> MAPA_CABECERA = (rs, fila) -> new Cabecera(
            rs.getLong("id"), rs.getLong("consulta_id"), rs.getString("medico"),
            rs.getObject("emitida_en", OffsetDateTime.class));

    private final JdbcClient jdbc;

    RecetaRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    Optional<Receta> porConsulta(long consultaId) {
        return jdbc.sql("""
                SELECT id, consulta_id, medico, emitida_en FROM clinica.recetas WHERE consulta_id = :consultaId
                """).param("consultaId", consultaId).query(MAPA_CABECERA).optional()
                .map(cabecera -> cabecera.receta(medicamentos(cabecera.id())));
    }

    List<Receta> porPaciente(long pacienteId) {
        return jdbc.sql("""
                SELECT r.id, r.consulta_id, r.medico, r.emitida_en,
                       m.nombre, m.dosis, m.frecuencia, m.duracion
                FROM clinica.consultas c
                JOIN clinica.recetas r ON r.consulta_id = c.id
                JOIN clinica.receta_medicamentos m ON m.receta_id = r.id
                WHERE c.paciente_id = :pacienteId
                ORDER BY r.emitida_en DESC, r.id DESC, m.posicion
                """).param("pacienteId", pacienteId).query(rs -> {
                    var datos = new LinkedHashMap<Cabecera, List<Receta.Medicamento>>();
                    while (rs.next()) {
                        datos.computeIfAbsent(MAPA_CABECERA.mapRow(rs, 0), cabecera -> new ArrayList<>())
                                .add(new Receta.Medicamento(rs.getString("nombre"), rs.getString("dosis"),
                                        rs.getString("frecuencia"), rs.getString("duracion")));
                    }
                    return datos.entrySet().stream()
                            .map(fila -> fila.getKey().receta(List.copyOf(fila.getValue()))).toList();
                });
    }

    Optional<Receta> crear(long consultaId, String medico, List<Receta.Medicamento> medicamentos) {
        return jdbc.sql("""
                INSERT INTO clinica.recetas (consulta_id, medico)
                VALUES (:consultaId, :medico)
                ON CONFLICT (consulta_id) DO NOTHING
                RETURNING id, consulta_id, medico, emitida_en
                """)
                .param("consultaId", consultaId).param("medico", medico).query(MAPA_CABECERA).optional()
                .map(cabecera -> {
                    guardarMedicamentos(cabecera.id(), medicamentos);
                    return cabecera.receta(medicamentos);
                });
    }

    private List<Receta.Medicamento> medicamentos(long recetaId) {
        return jdbc.sql("""
                SELECT nombre, dosis, frecuencia, duracion FROM clinica.receta_medicamentos
                WHERE receta_id = :recetaId ORDER BY posicion
                """).param("recetaId", recetaId).query((rs, fila) -> new Receta.Medicamento(
                rs.getString("nombre"), rs.getString("dosis"), rs.getString("frecuencia"), rs.getString("duracion")))
                .list();
    }

    private void guardarMedicamentos(long recetaId, List<Receta.Medicamento> medicamentos) {
        int posicion = 1;
        for (Receta.Medicamento item : medicamentos) {
            jdbc.sql("""
                    INSERT INTO clinica.receta_medicamentos (receta_id, posicion, nombre, dosis, frecuencia, duracion)
                    VALUES (:recetaId, :posicion, :nombre, :dosis, :frecuencia, :duracion)
                    """)
                    .param("recetaId", recetaId).param("posicion", posicion++).param("nombre", item.nombre())
                    .param("dosis", item.dosis()).param("frecuencia", item.frecuencia()).param("duracion", item.duracion())
                    .update();
        }
    }
}
