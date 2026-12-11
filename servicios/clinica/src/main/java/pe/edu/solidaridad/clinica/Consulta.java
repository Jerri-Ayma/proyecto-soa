package pe.edu.solidaridad.clinica;

import java.time.OffsetDateTime;

public record Consulta(
        long id, long pacienteId, long citaId, String medico, OffsetDateTime registradaEn,
        String motivo, String sintomas, String diagnostico, String observaciones, String modalidad
) {
}
