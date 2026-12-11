package pe.edu.solidaridad.citas;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;
import java.time.LocalTime;

public record Turno(
        @Positive long especialidadId,
        @NotNull LocalDate fecha,
        @NotNull LocalTime hora,
        Modalidad modalidad
) {
    public enum Modalidad { PRESENCIAL, TELECONSULTA }
}
