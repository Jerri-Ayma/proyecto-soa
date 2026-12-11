package pe.edu.solidaridad.farmacia;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;

record CantidadEntrega(@Positive @Max(20) int posicion, @Positive @Max(9999) int cantidad) {
}
