package pe.edu.solidaridad.citas;

import java.math.BigDecimal;

public record ResumenCitas(long programadas, long atendidas, long canceladas, long inasistencias,
                           IndicadoresCitas indicadores, Satisfaccion satisfaccion) {
    record Satisfaccion(BigDecimal promedio, long respuestas) {}
}
