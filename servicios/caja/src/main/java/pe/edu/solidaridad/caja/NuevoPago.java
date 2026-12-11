package pe.edu.solidaridad.caja;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.LocalDateTime;

record NuevoPago(
        @NotNull Comprobante.Metodo metodo,
        @NotNull Comprobante.Tipo tipo,
        @Positive long especialidadId,
        @NotNull LocalDateTime inicioCita,
        @NotNull @Positive @Digits(integer = 8, fraction = 2) BigDecimal importeEsperado
) {
}
