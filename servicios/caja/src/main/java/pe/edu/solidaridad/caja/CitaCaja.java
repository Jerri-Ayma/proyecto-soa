package pe.edu.solidaridad.caja;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CitaCaja(long id, String paciente, String dni, long especialidadId, String especialidad,
                      LocalDateTime inicio, String estado, BigDecimal tarifa, boolean compensacionPendiente) {
}
