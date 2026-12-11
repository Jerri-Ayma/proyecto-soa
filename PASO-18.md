# Paso 18 · Analítica clínica

En **Administración → Reportes**, el filtro de fechas actualiza los tres totales y la tabla por **especialidad y modalidad**. Cada fila muestra cuántas citas de esa combinación están **Programadas**, **Atendidas** o **Canceladas**.

## Probar en el portal

1. En IntelliJ, detén **CitasApplication** y **GatewayApplication**. Ejecuta **Lifecycle → compile** en `citas` y `gateway` e inicia ambos servicios. Deja **AutenticacionApplication** en ejecución y recarga el portal.
2. Entra como **admin**, abre **Reportes** y selecciona un rango que contenga citas conocidas. Pulsa **Consultar**.
3. Comprueba el **Desglose por especialidad y modalidad** debajo de los totales. Busca la especialidad de una de tus citas presenciales o teleconsultas y revisa que se cuente en su estado actual. La suma de cada columna debe coincidir con la tarjeta superior de ese estado.
4. Consulta una fecha sin citas. Deben verse los tres totales en **0** y el mensaje **No hay citas en este rango**.

## Criterio del reporte

- El rango incluye ambos días y usa la fecha del turno en hora de Lima. Cada cita cuenta una sola vez, en su estado actual.
- La tabla muestra las combinaciones de especialidad y modalidad con al menos una cita en el periodo. Dentro de una fila, los estados sin citas se muestran con **0**.
- El servicio de Citas usa los registros ya existentes en PostgreSQL. Un solo agrupamiento alimenta tanto el desglose como los totales. Gateway y Citas restringen la consulta a **Administración**.
- `GET /api/v1/reportes/citas/desglose` devuelve `resumen` y `desglose`. La ruta `GET /api/v1/reportes/citas` conserva la respuesta de totales del paso 15. Ambas aceptan `desde` y `hasta` en formato `AAAA-MM-DD`.
