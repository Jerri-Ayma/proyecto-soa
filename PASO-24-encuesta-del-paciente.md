# Paso 24 · Encuesta del paciente

Al guardar una atención, Citas deja una invitación en **Correo de prueba** si el paciente tiene un correo de demostración terminado en `.test`. El enlace vence después de siete días y admite una sola calificación entera de 1 a 5. Las calificaciones ya registradas se conservan.

## Prueba local

1. Mantén activos PostgreSQL, Pacientes y Autenticación. Reinicia **CitasApplication** y espera que Flyway aplique `V8__encuesta_del_paciente.sql`. Después reinicia **NotificacionesApplication** y **GatewayApplication**. Recarga el portal.
2. Entra como **Administración → Correo de prueba** y busca un mensaje **Encuesta de atención CITA-…**. La migración crea invitaciones para las citas atendidas que aún no tienen calificación y pertenecen a pacientes con correo `.test`. Si no tienes una cita elegible, registra un paciente ficticio con un correo como `paciente@example.test`, reserva una cita, págala en Caja y guarda la consulta como Médico. Vuelve al buzón y pulsa **Actualizar** después de unos segundos.
3. Pulsa **Responder encuesta**. La encuesta abre en otra pestaña y se puede completar sin iniciar sesión. Elige una nota y pulsa **Enviar respuesta**. Si vuelves a abrir el mismo enlace e intentas enviarlo de nuevo, el portal indica que el enlace ya no está disponible.
4. Regresa a **Administración → Reportes** y consulta el rango que incluya la **fecha del turno**. El total debe aumentar en una respuesta y el promedio debe incorporar la nueva nota.

El buzón es local. La invitación se guarda junto con el cambio a **Atendida** y el envío de la respuesta actualiza el indicador que ya usa Administración.
