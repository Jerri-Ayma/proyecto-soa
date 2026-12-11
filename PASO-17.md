# Paso 17 · Teleconsulta

Recepción elige **Presencial** o **Teleconsulta** al reservar una cita. En Atención médica, las citas de teleconsulta pagadas ofrecen **Abrir sala**. La sala es una pantalla local de demostración que permite abrir el formulario de atención.

## Arranque en IntelliJ

1. Detén **CitasApplication** y **ClinicaApplication**. Ejecuta **Lifecycle → compile** en `citas` y `clinica`.
2. Inicia primero **CitasApplication**. Flyway aplica **4 - modalidad de citas**. Cuando aparezca `Started CitasApplication`, inicia **ClinicaApplication**.
3. Deja **PacientesApplication**, **AutenticacionApplication**, **CajaApplication** y **GatewayApplication** en ejecución. Recarga el portal local.

## Prueba en el portal

1. Como **Recepción**, busca un paciente ficticio y pulsa **Reservar cita**. Elige especialidad, fecha, horario y modalidad **Teleconsulta**. Confirma y anota el código `CITA-…`.
2. Como **Caja**, registra el pago de prueba de esa cita.
3. Como **Médico**, busca al paciente por DNI. En **Citas programadas**, localiza el código, comprueba que la modalidad sea **Teleconsulta** y pulsa **Abrir sala**. Si la ficha estaba abierta antes del pago, pulsa **Actualizar citas**.
4. En **Sala de demostración**, pulsa **Registrar consulta**. Completa el formulario con datos ficticios y pulsa **Guardar y marcar atendida**.
5. En **Historia clínica**, abre la consulta y verifica que indique el mismo código `CITA-…` y la modalidad **Teleconsulta**.

## Cómo se conserva la modalidad

- Citas guarda la modalidad en la reserva. Las citas anteriores y las reservas que omiten la modalidad quedan como **Presencial**. Si una edición omite la modalidad, conserva la que ya tenía la cita.
- Clínica muestra en la historia la modalidad de la cita vinculada. Se conserva el flujo de cobro previo a la atención. La misma cita puede atenderse una sola vez.
- La sala es una simulación dentro del portal. La atención se registra en la historia con el formulario habitual.
