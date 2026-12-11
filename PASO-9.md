# Paso 9 · Notificaciones

La fase 3 del PDF contempla confirmar el registro del paciente por correo, comunicarle la emisión de una receta y avisar a Farmacia. Esta entrega usa un buzón de demostración local y una cola en PostgreSQL. El buzón admite direcciones de prueba como `ana@example.test`. Farmacia recibe un aviso al emitir cada nueva receta, incluso si el paciente carece de correo.

## Arranque en IntelliJ

1. En el panel **Maven**, pulsa **+** e importa `servicios/notificaciones/pom.xml`.
2. Detén **PacientesApplication**, **ClinicaApplication** y **GatewayApplication**. Compila `pacientes`, `clinica`, `gateway` y `notificaciones` con **Lifecycle → compile**.
3. Inicia **PacientesApplication** y espera `Started PacientesApplication`. Flyway aplicará la migración **2 - cola notificaciones**. Luego inicia **ClinicaApplication** y espera `Started ClinicaApplication`. Su migración **4 - notificar receta** habilita el aviso al emitir una receta.
4. Ejecuta **NotificacionesApplication** con el módulo `notificaciones`, la clase `pe.edu.solidaridad.notificaciones.NotificacionesApplication` y la misma variable `DB_PASSWORD` que Clínica. Copia también sus variables `DB_URL` y `DB_USER` si las usa. Espera `Started NotificacionesApplication` en el puerto **8086**.
5. Inicia **GatewayApplication** y recarga el portal. Deja ejecutándose Autenticación, Citas y Farmacia para probar el flujo completo. Todos los servicios que usan PostgreSQL deben apuntar a la misma base `solidaridad`.

## Prueba en el portal

1. Como **Recepción**, registra un paciente ficticio nuevo con un DNI de prueba y un correo como `ana@example.test`. Reserva una cita para el mismo paciente.
2. Como **admin**, abre **Correo de prueba**. Pulsa **Actualizar** si acabas de registrar al paciente. Debe aparecer **Confirmación de registro** con el correo de prueba.
3. Como **Médico**, busca al paciente, guarda la consulta de la cita y emite una **receta nueva** con datos ficticios.
4. Como **admin**, vuelve a **Correo de prueba** y verifica el mensaje **Receta digital REC-…** con el mismo código y los renglones de la receta.
5. Como **Farmacia**, abre **Farmacia → Avisos** y pulsa **Ver receta REC-…**. Se abrirá el registro de la receta con su estado actual de dispensación.

Los mensajes aparecen después de que el servicio procesa la cola. Si el servicio estaba detenido, al volver a iniciarlo publica los mensajes pendientes. Los registros y recetas anteriores a la migración conservan su historial y no generan avisos retroactivos.

## Qué hace cada parte

- **Migraciones de Pacientes y Clínica.** Registran el evento dentro de la misma transacción que el alta o la receta. Al guardar una receta, la migración recoge sus medicamentos después de que todos se hayan insertado.
- **NotificacionesApplication y Bandeja.** Ejecutan un proceso periódico que publica los registros pendientes por lotes en el buzón local. La restricción única evita mensajes duplicados para el mismo evento y canal.
- **Gateway y portal.** El buzón de correo está restringido a Administración. El aviso de Farmacia incluye el código de la receta y abre la vista de Farmacia, con sus permisos habituales.

Esta entrega simula la entrega por correo y sustituye RabbitMQ y SMTP por PostgreSQL para la prueba local sin Docker. Los mensajes quedan dentro del sistema y se muestran hasta 50 por bandeja.
