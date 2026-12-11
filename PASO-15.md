# Paso 15 · Reporte de citas para Administración

El reporte muestra cuántas citas están **Programadas**, **Atendidas** o **Canceladas** en el rango seleccionado. Usa la fecha del turno en hora de Lima e incluye ambos días del filtro. Cada cita cuenta una sola vez, según su estado actual. Si una cita fue reprogramada, cuenta en su nueva fecha.

## Probar en el portal

1. En IntelliJ, detén **CitasApplication** y **GatewayApplication**. Ejecuta **Lifecycle → compile** en `citas` y `gateway`, arranca ambos servicios y deja **AutenticacionApplication** en ejecución.
2. Abre el portal local y entra como **admin**. En **Reportes** se carga el mes actual.
3. Selecciona **Desde** y **Hasta** y pulsa **Consultar**. Para verificar los totales, puedes elegir un solo día en el que conozcas las citas y sus estados.
4. Consulta un día sin citas. Los tres contadores deben mostrar **0**. Prueba también un rango con la fecha final anterior a la inicial. El formulario debe pedir que lo corrijas.
5. Entra como **Recepción**. Comprueba que **Reportes** solo aparece en el menú de Administración.

La consulta usa las citas que ya están en PostgreSQL. No es necesario ingresar nuevos registros para probarla.

## Cómo funciona

- El portal envía las fechas a `GET /api/v1/reportes/citas?desde=AAAA-MM-DD&hasta=AAAA-MM-DD`. Gateway y Citas exigen el rol **Administración**.
- PostgreSQL cuenta los tres estados en una consulta sobre `citas.reservas`. La respuesta contiene los totales, sin nombres, DNI ni datos clínicos.
