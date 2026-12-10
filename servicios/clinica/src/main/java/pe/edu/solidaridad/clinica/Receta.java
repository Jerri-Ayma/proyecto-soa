package pe.edu.solidaridad.clinica;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.util.List;

public record Receta(long id, long consultaId, String medico, OffsetDateTime emitidaEn, List<Medicamento> medicamentos) {

    public String getCodigo() {
        return "REC-" + id;
    }

    public record Medicamento(
            @NotBlank @Size(max = 160) String nombre,
            @NotBlank @Size(max = 120) String dosis,
            @NotBlank @Size(max = 120) String frecuencia,
            @NotBlank @Size(max = 120) String duracion
    ) {
        Medicamento sinEspaciosExteriores() {
            return new Medicamento(nombre.strip(), dosis.strip(), frecuencia.strip(), duracion.strip());
        }
    }
}
