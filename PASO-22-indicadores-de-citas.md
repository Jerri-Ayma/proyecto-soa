# Paso 22 · Indicadores operativos de citas

La Fase 5 del documento (pág. 45) y la sección de indicadores de citas (págs. 49–50) proponen medir cancelaciones, inasistencias y el tiempo entre la reserva y la atención.

| Indicador | Cálculo |
| --- | --- |
| Tasa de cancelación | Citas canceladas divididas entre todas las citas del período. |
| Tasa de inasistencia | Citas marcadas como **No asistió** divididas entre la suma de atendidas e inasistencias. Las citas aún programadas y las canceladas quedan fuera del denominador. |
| Tiempo promedio hasta la atención | Promedio de días transcurridos entre la reserva original y el registro de la atención. El reporte muestra cuántas citas cuentan para ese promedio. |

El período filtra por fecha del turno en hora de Lima e incluye ambos extremos. El resumen y el desglose por especialidad y modalidad usan las mismas reglas. Si falta una base de cálculo, el portal muestra **Sin datos**. Las reservas anteriores a este paso conservan su fecha de reserva desconocida y quedan fuera del promedio.

## Prueba local

1. Detén y vuelve a ejecutar **CitasApplication** en IntelliJ con su `DB_PASSWORD` habitual. Flyway aplicará `V6__indicadores_de_citas.sql`. Mantén activos PostgreSQL, Pacientes, Autenticación y Gateway, y recarga el portal. Para probar una atención nueva también hacen falta Caja y Clínica.
2. Entra como **Recepción**, busca un paciente ficticio y abre **Citas**. En una cita aún programada cuyo turno de 30 minutos terminó, pulsa **Marcar inasistencia** y confirma. Comprueba que aparezca como **No asistió** en el filtro **Inasistencias**. En una cita futura no debe aparecer la acción.
3. Entra como **Administración**, abre **Reportes** y selecciona el día del turno que acabas de marcar. Comprueba que aumente el total de inasistencias y que la especialidad y la modalidad de la cita coincidan con las del desglose.
4. Para comprobar el promedio, reserva una cita nueva de prueba, regístrala como pagada en Caja y guarda su consulta como Médico. Consulta el reporte para la fecha del turno. El número de citas con fechas registradas debe aumentar en una. Si completas el flujo en pocos minutos, el promedio en días puede redondearse a cero.

Marcar una inasistencia impide registrar una consulta o un pago nuevo para esa cita. Si ya había un pago, el comprobante se sigue pudiendo consultar en Caja.
