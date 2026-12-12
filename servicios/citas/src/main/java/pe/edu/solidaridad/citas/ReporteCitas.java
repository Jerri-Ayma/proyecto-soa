package pe.edu.solidaridad.citas;

import java.util.List;

public record ReporteCitas(ResumenCitas resumen, List<Fila> desglose) {

    record Fila(long especialidadId, String especialidad, String modalidad,
                long programadas, long atendidas, long canceladas, long inasistencias,
                IndicadoresCitas indicadores) {}
}
