package pe.edu.solidaridad.clinica;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public record NuevaConsulta(
        @Positive long citaId,
        @Positive long especialidadId,
        @NotNull LocalDateTime inicioCita,
        @NotBlank @Size(max = 200) String motivo,
        @Size(max = 2000) String sintomas,
        @NotBlank @Size(max = 1000) String diagnostico,
        @Size(max = 2000) String observaciones
) {
}
