# Paso 16 · Laboratorio

Un médico solicita un examen desde una consulta registrada. El rol **Laboratorio** abre la solicitud pendiente y guarda un resultado ficticio. Después, el médico puede consultar el resultado en la misma consulta de la historia clínica.

## Arranque en IntelliJ

1. Detén **AutenticacionApplication**, **ClinicaApplication** y **GatewayApplication**. Ejecuta **Lifecycle → compile** en `autenticacion`, `clinica` y `gateway`.
2. Inicia **AutenticacionApplication** y **ClinicaApplication** con sus configuraciones actuales. Flyway aplica **5 - agregar rol laboratorio** y **5 - examenes laboratorio**, respectivamente.
3. Inicia **GatewayApplication** y recarga el portal. Deja **PacientesApplication** y **CitasApplication** en ejecución para buscar al paciente desde Atención médica. Laboratorio funciona dentro del servicio de Clínica en el puerto 8083.

## Prueba en el portal

1. Como **admin**, ve a **Usuarios → Nueva cuenta** y crea, por ejemplo, `laboratorio_01` con el rol **Laboratorio**.
2. Como **Médico**, busca un paciente ficticio que ya tenga una consulta. Abre la consulta en **Historia clínica**, pulsa **Solicitar examen**, escribe *Examen de demostración* y pulsa **Enviar solicitud**. Anota el código `EXA-…`.
3. Como **Laboratorio**, ve a **Solicitudes pendientes**. Busca ese mismo código, pulsa **Registrar resultado**, escribe *Resultado de prueba para el proyecto* y pulsa **Guardar resultado**. La solicitud sale de la lista de pendientes.
4. Vuelve a la misma consulta como **Médico**. Pulsa **Actualizar exámenes** si ya estaba abierta. Comprueba que el mismo `EXA-…` figure como **Resultado registrado**, con el texto, el usuario que lo registró y la fecha.

## Registro y permisos

- Una consulta puede tener varios exámenes. Cada solicitud queda vinculada a la consulta y conserva el usuario y la fecha de solicitud.
- Laboratorio ve el examen y los datos de identificación del paciente en sus solicitudes pendientes. Gateway y Clínica reservan el acceso a la historia clínica para Médico.
- Cada solicitud admite un resultado. Si dos personas intentan guardarlo a la vez, la primera operación que se confirma queda registrada y la otra recibe un conflicto.
