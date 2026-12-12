package pe.edu.solidaridad.citas;

import java.math.BigDecimal;

public record IndicadoresCitas(BigDecimal tasaCancelacion, BigDecimal tasaInasistencia,
                              BigDecimal diasHastaAtencion, long citasConTiempo) {}
