# Registro de pacientes en BPM

Al guardar una ficha, Recepción obtiene un código **PAC-…**. Cuando el paciente tiene un correo terminado en `.test`, el proceso espera hasta que Notificaciones publica el mensaje con el código **PAC-…** en **Correo de prueba**. Si la ficha se crea sin una dirección de prueba, se cierra como **Ficha registrada sin correo de prueba**. Si se elimina la ficha mientras el mensaje está pendiente, el proceso cierra como **Confirmación retirada**.

```mermaid
flowchart LR
    A["Recepción guarda la ficha"] --> B{"¿Tiene correo de prueba?"}
    B -->|Sí| E["Flowable habilita la publicación"]
    E --> C["Esperar confirmación"]
    B -->|No| D["Registro cerrado"]
    C -->|Publicado o retirado| D
```

**Administración → Reportes → Tiempos de admisión** muestra el promedio y las muestras de registro y agendamiento. El tiempo comienza cuando el servicio inicia el procesamiento del alta o de la reserva y termina cuando la guarda en PostgreSQL. El filtro toma el día del registro o la reserva en Lima. Las fichas y reservas anteriores a sus respectivas migraciones quedan fuera de estas mediciones.

## Alta orquestada por Flowable

Al guardar una ficha desde el portal, Gateway envía el `POST /api/v1/pacientes` a Citas. Flowable ejecuta **Crear ficha en Pacientes** y devuelve el resultado del servicio, incluidos el conflicto por DNI duplicado y la ubicación de la ficha nueva. Pacientes conserva la validación, la transacción y la auditoría con la cuenta de Recepción.

El alta y el seguimiento de la confirmación de correo tienen instancias distintas. El alta guarda el identificador de la ficha y el estado HTTP. La ficha registrada genera el evento que inicia **Registro de pacientes**, donde se sigue el correo de prueba. Los datos de la solicitud y el JWT se usan en memoria durante la llamada.

Si se pierde la respuesta del servicio, el portal indica que se debe buscar el DNI antes de volver a enviar. El motor evita repetir automáticamente una escritura de resultado incierto.

## Prueba en IntelliJ

1. Detén Gateway, Notificaciones, Citas y Pacientes. En la ventana **Maven**, ejecuta **Lifecycle → compile** en estos módulos.
2. Inicia **PacientesApplication** para que Flyway aplique `V4__eventos_del_registro_de_pacientes.sql` y `V5__confirmacion_autorizada_por_bpm.sql`. Luego inicia **CitasApplication** para desplegar el [nuevo modelo BPMN](servicios/citas/src/main/resources/procesos/registro-de-pacientes.bpmn20.xml). Inicia **NotificacionesApplication** con la versión actual y luego **GatewayApplication**. Mantén activos PostgreSQL y Autenticación. Recarga el portal.
3. Entra como **Recepción**, registra una ficha ficticia con un correo como `paciente@example.test` y anota su código **PAC-…**. Puedes verlo en la ficha.
4. Entra como **Administración**, abre **Procesos → Registro de pacientes** y consulta ese código. Comprueba **Confirmación publicada** y abre **Correo de prueba** para ver el mensaje. Si el proceso aún está pendiente, espera unos segundos y pulsa **Actualizar**.
5. Abre **Reportes** y elige la fecha de hoy según Lima. Debe aumentar el número de mediciones de registro. Reserva también una cita para comprobar el indicador de agendamiento. Elige en el reporte el día en que la reservaste.

El [contrato de procesos y admisión](openapi-procesos.yaml) documenta las rutas utilizadas. La [prueba integral](cierre-academico.md#pruebas-y-contratos) comprueba el registro, la confirmación, las tres transiciones médicas y los indicadores.

## Comprobar los cierres del registro

Usa una base de demostración y fichas ficticias. Para aislar las dos ramas que no publican correo, deja activos Pacientes, Autenticación, Citas y Gateway con la [configuración local](guia-de-arranque.md). Puedes iniciar Notificaciones al finalizar los dos primeros casos.

| Caso | Pasos | Resultado esperado en Administración → Procesos → Registro de pacientes |
| --- | --- | --- |
| Alta sin correo de prueba | Registra como Recepción una ficha sin correo. Anota su código y búscalo como Administración en Procesos. | **Ficha registrada sin correo de prueba** (`SIN_CORREO_DE_PRUEBA`). La instancia termina y no se encola un mensaje. |
| Ficha retirada con el correo pendiente | Con Notificaciones detenido, registra como Recepción otra ficha con correo `.test`. Busca el código como Administración y espera a que quede pendiente de confirmación. En **Pacientes**, busca esa ficha sin citas ni historia y usa **Dar de baja** como Administración para eliminarla. Vuelve a consultar el mismo código en Procesos. | **Confirmación retirada** (`CONFIRMACION_RETIRADA`). Se cierra la misma instancia, se elimina el mensaje pendiente y la consulta de la ficha devuelve `404`. |
| Control de publicación | Inicia Notificaciones y registra una tercera ficha con otra dirección `.test`. Consulta su proceso y el buzón. | **Confirmación publicada** (`CONFIRMACION_PUBLICADA`). El correo de control contiene el código `PAC-…` y el destinatario de la ficha retirada sigue ausente del buzón. |

Pulsa **Actualizar** si el evento aún se está procesando. El estado también se puede comprobar en `GET /api/v1/procesos/pacientes/{id}` con una sesión de Administración. La baja de una ficha sin vínculos se realiza mediante `DELETE /api/v1/pacientes/{id}`; la prueba de cierre comprobó que Recepción recibe `403`.

El 13 de diciembre de 2026 se comprobaron los tres casos por API sobre PostgreSQL 19 aislado. Se verificó el final de las dos instancias en `bpm.act_hi_procinst`, el orden `REGISTRADO → RETIRADO` en el caso de baja y la ausencia del mensaje retirado incluso después de iniciar Notificaciones. [Resultados de la verificación final](validacion-academica.md#verificación-final-del-arranque-y-el-registro-bpm).
