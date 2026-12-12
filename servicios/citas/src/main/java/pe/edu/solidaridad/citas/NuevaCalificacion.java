package pe.edu.solidaridad.citas;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;

record NuevaCalificacion(
        @NotNull @Pattern(regexp = "[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}") String token,
        @NotNull @Min(1) @Max(5) @Digits(integer = 1, fraction = 0) BigDecimal calificacion) {}
