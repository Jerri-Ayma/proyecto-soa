package pe.edu.solidaridad.citas;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record NuevaCita(@Positive long pacienteId, @Valid @NotNull Turno turno) {
}
