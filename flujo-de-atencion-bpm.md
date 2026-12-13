# Flujo BPM de atención

Flowable ejecuta el [modelo BPMN de atención médica](servicios/citas/src/main/resources/procesos/atencion-medica.bpmn20.xml) dentro de Citas. PostgreSQL conserva la instancia y sus tareas. **Administración → Procesos** muestra la tarea activa, el resultado y los tiempos a partir del código de reserva.

```mermaid
flowchart LR
    R["Recepción · reservar"] --> C["Caja · registrar pago"]
    C -->|Pago confirmado| M["Médico · registrar consulta"]
    C -->|Cancelación o inasistencia| F["Proceso cerrado"]
    M -->|Atención o inasistencia| F
    M -->|Anulación del comprobante| A["Flowable confirma con Caja y compensa el pago"]
    A --> C
```

Cada cambio confirmado de la cita deja un evento en PostgreSQL. Citas aplica los eventos pendientes en orden, dentro de la misma transacción que actualiza el motor. Si falla la actualización, el evento sigue pendiente para reintentarse. El motor usa el código de la cita como clave de seguimiento.

| Etapa | Intervalo medido |
| --- | --- |
| Recepción | Desde que Citas recibe la solicitud de reserva hasta que guarda el turno. |
| Caja | Desde que queda guardada la reserva hasta el pago o el cierre de la cita. |
| Médico | Desde el pago hasta el registro de la consulta o el cierre por inasistencia. |

El tiempo de Caja o Médico incluye la espera en esa etapa. Mientras la etapa está abierta, **Actualizar** vuelve a calcular el tiempo transcurrido. El seguimiento se genera para reservas nuevas creadas después de aplicar la migración.

## Guardar la consulta desde Flowable

Al guardar una consulta, Gateway envía la solicitud a Citas. Flowable ejecuta **Guardar consulta en Clínica** con la sesión del médico. Clínica comprueba el turno y el pago, guarda la consulta y marca la cita como **Atendida** en una misma transacción. La confirmación de Clínica genera el evento que cierra la instancia de atención de la cita.

El registro de la consulta tiene una instancia de ejecución propia que conserva el identificador del paciente, el de la consulta creada y el estado HTTP. El contenido clínico y el JWT se usan en memoria. Si Clínica no responde, actualiza la historia antes de intentar el registro otra vez.

Para desplegar las tareas de registro, recompila y reinicia **CitasApplication** y **GatewayApplication**. Mantén disponibles Pacientes y Clínica. Si usas puertos personalizados, configura en Citas `PACIENTES_URL` y `CLINICA_URL` con las direcciones directas de esos servicios.

## Prueba en IntelliJ

1. En la ventana **Maven**, recarga el módulo de Citas para descargar Flowable. Con PostgreSQL activo, reinicia **CitasApplication**. Espera que termine el arranque y que Citas despliegue los modelos BPMN de atención y registro.
2. Reinicia **GatewayApplication**. Mantén activos Pacientes, Autenticación, Caja y Clínica. Recarga el portal.
3. Como **Recepción**, reserva una cita ficticia nueva y anota su código. En **Administración → Procesos**, escribe ese código y pulsa **Consultar**. Debe aparecer **Pendiente en Caja**.
4. Como **Caja**, registra el pago de esa cita. Vuelve a consultar el proceso en Administración. Debe aparecer **Pendiente en Médico** con el tiempo de Caja.
5. Como **Médico**, guarda la consulta. Consulta el mismo código en Administración. Debe aparecer **Atención completada**, con las tres etapas y sus tiempos.

La sincronización se ejecuta aproximadamente una vez por segundo. Si consultas justo después de una acción, vuelve a consultar el código o pulsa **Actualizar**.
