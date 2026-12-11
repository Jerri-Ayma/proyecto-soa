# Paso 10 · Integración del flujo de atención

Esta entrega conecta los recorridos de registro de paciente y atención médica de la fase 3 del documento. El portal usa el código de la cita para pasar de Recepción a Caja y muestra el estado del pago en Recepción y Clínica. Los cobros de este entorno generan comprobantes de demostración.

## Arranque en IntelliJ

1. Detén **CitasApplication**, **CajaApplication** y **ClinicaApplication**. En Maven, ejecuta **Lifecycle → compile** en `citas`, `caja` y `clinica`.
2. Inicia **CitasApplication** y espera `Started CitasApplication`. Flyway aplica **3 - requerir pago para atender**. Luego inicia **CajaApplication** y espera `Started CajaApplication`. Su migración **2 - reflejar pago en citas** recupera el estado de los pagos anteriores y registra los nuevos.
3. Inicia **ClinicaApplication**. Usa las mismas configuraciones de base de datos para las tres aplicaciones. Los demás servicios, incluido **GatewayApplication**, también deben estar en ejecución para seguir el recorrido completo.
4. Recarga el portal en `http://127.0.0.1:5173/`. Si está cerrado, ejecuta `npm.cmd run dev` desde `frontend`.

## Prueba de punta a punta

1. Como **Recepción**, registra un paciente ficticio, por ejemplo con el correo `paciente10@example.test`, y reserva una cita nueva. Anota el código `CITA-…`. En **Admin → Correo de prueba**, comprueba la confirmación de registro.
2. Como **Médico**, busca al mismo paciente. En **Citas programadas**, comprueba que la cita indica **Pendiente de pago** y pide registrar el pago en Caja.
3. Como **Caja**, busca ese código y registra un pago de prueba. Anota el código de la boleta o factura. El cobro deja la cita **Programada** y **Pagada**.
4. Como **Médico**, busca al paciente o pulsa **Actualizar citas** si dejaste abierta esa vista. Ahora puedes pulsar **Registrar consulta** y **Guardar y marcar atendida**. Emite una receta con datos ficticios y anota el código `REC-…`.
5. Como **Farmacia**, abre **Avisos** y usa **Ver receta REC-…**. En **Correo de prueba** también puedes comprobar el aviso para el paciente. En **Recepción → Citas**, verifica que el mismo código `CITA-…` aparezca **Atendida** y **Pagada**.

## Reglas del flujo

- Caja guarda el comprobante y actualiza el estado del pago en una sola transacción. Para marcar la cita como atendida, Clínica comprueba en la base de datos que siga programada, corresponda al paciente y tenga el pago registrado.
- Una cita programada con un pago registrado queda bloqueada para reprogramación y cancelación. La devolución o anulación de comprobantes requeriría un flujo propio.
- La migración conserva los comprobantes y las atenciones existentes. Si una cita anterior ya estaba atendida, sigue disponible en la historia clínica, aunque carezca de un pago.
- El recorrido se coordina entre los módulos existentes y PostgreSQL. Esta entrega se ejecuta localmente sin motor BPM ni Docker.
