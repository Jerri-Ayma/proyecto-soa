# Paso 11 · Pruebas integrales

La fase 4 del documento (página 45) comienza con pruebas de funcionamiento, rendimiento y seguridad. El script `probar-integracion.ps1` ejecuta esas comprobaciones contra el Gateway local con los contratos del proyecto. Para iniciar sesión usa `usuario` y `clave`, y verifica `accessToken`, `tokenType`, `expiresIn` y `rol`.

## Antes de ejecutar la prueba

1. En Windows, inicia PostgreSQL y usa tu base local de demostración `solidaridad`.
2. En IntelliJ, deja en ejecución Pacientes (8080), Citas (8081), Autenticación (8082), Clínica (8083), Farmacia (8084), Caja (8085), Notificaciones (8086) y Gateway (8090). Si acabas de actualizar desde el paso 10, inicia Citas antes de Caja.
3. Ten a mano tu cuenta administradora del portal. El script pide la contraseña en un campo oculto.

El script crea un paciente ficticio con correo `.test`, una cita, un comprobante de demostración, una consulta, una receta y un producto de inventario exclusivo de la ejecución. También crea cinco cuentas `p11.…` con claves aleatorias y las desactiva al terminar, incluso si falla una comprobación. Los registros de prueba quedan visibles para que puedas revisarlos. Cada ejecución completa ocupa un turno de Medicina General. También comprueba el perfil propio de los seis roles, la confirmación de alta y de reserva, su reenvío y el listado auditado de recetas por paciente. Verifica el acceso autorizado a la consulta, la inasistencia rechazada en una cita atendida y el efecto de una encuesta de un solo uso en el reporte.

## Ejecutar desde PowerShell

```powershell
Set-Location 'C:\Users\jerri\Downloads\proyecto-soa'
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\probar-integracion.ps1
```

El parámetro `-ReporteCsv` guarda el resumen de rendimiento en un archivo nuevo.

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\probar-integracion.ps1 -Muestras 20 -ReporteCsv .\rendimiento-paso11.csv
```

La prueba usa el puerto 8090 y hace las solicitudes a `127.0.0.1`. Si configuraste otro puerto local, indícalo con `-PuertoGateway`. El portal web solo se necesita para la revisión visual.

## Funcionamiento

| Comprobación | Resultado esperado |
| --- | --- |
| Editar una ficha ficticia | La API actualiza sus datos y una consulta posterior por ID confirma que se guardaron. |
| Consultar la agenda del día | Recepción filtra por fecha, especialidad y estado. La cita cambia de lista al guardar la atención. |
| Registrar y buscar el paciente | Alta 201 y búsqueda 200 con el mismo DNI. Alta duplicada 409 y DNI inválido 400. |
| Reservar el turno | Alta 201, cita programada y pendiente de pago. Reservar el mismo turno devuelve 409. |
| Intentar atender antes de pagar | La API devuelve 409 y la historia sigue sin consultas. |
| Cobrar y volver a abrir el comprobante | Cobro 201 y consulta 200 con el mismo código e importe. El cobro duplicado devuelve 409. |
| Registrar la consulta y emitir la receta | La consulta y la receta devuelven 201. La cita figura atendida y pagada. |
| Consultar las notificaciones | Aparecen la confirmación de registro, el correo de receta y el aviso de Farmacia. |
| Dispensar | Con stock inicial 10, solicitar 11 devuelve 409 y conserva el saldo. Entregar 2 devuelve 201 y deja 8. Repetir la entrega devuelve 409. |

Anota los códigos que imprime el script. Con tus cuentas habituales, puedes buscar la cita en **Recepción**, abrir el comprobante en **Caja**, comprobar la consulta y la receta desde **Atención médica**, y abrir la receta desde **Farmacia → Avisos**. En Farmacia debe figurar **Dispensada**. Como **admin**, revisa **Correo de prueba**.

## Seguridad

Cada fila de la siguiente matriz corresponde a una lectura por el Gateway. El script espera **200** para los roles indicados, **403** para los demás roles autenticados y **401** sin sesión.

| Recurso | Roles autorizados |
| --- | --- |
| Usuarios y correo de prueba | Administración |
| Búsqueda de paciente | Administración, Recepción y Médico |
| Padrón paginado | Administración y Recepción |
| Citas del paciente | Recepción y Médico |
| Historia clínica | Médico |
| Consulta de una cita en Caja | Caja |
| Receta y avisos en Farmacia | Farmacia |
| Solicitudes pendientes de Laboratorio | Laboratorio |

También verifica que Médico reciba **403** al intentar reservar una cita y que las cuentas temporales desactivadas reciban **401** al intentar iniciar una sesión nueva. La matriz comprueba el control de acceso de estas rutas en el entorno local.

## JWT de acceso vencido

En IntelliJ, abre `JwtVencidoTest.java` en `servicios/gateway/src/test/java/pe/edu/solidaridad/gateway` y ejecuta la clase desde el triángulo verde. Desde la raíz también puedes ejecutar el objetivo Maven con `mvn -f servicios/gateway/pom.xml "-Dtest=JwtVencidoTest" test`.

La prueba arranca su propio Gateway y un emisor local en puertos libres. Envía dos JWT firmados por la misma clave a la misma ruta protegida. Espera **200** con el vigente y **401** con el vencido, y comprueba que solo el primero llegue al servicio simulado. Puedes ejecutarla con tu portal abierto.

## Rendimiento

Se miden inicio de sesión, búsqueda por DNI, citas del paciente, historia clínica y consulta de receta en Farmacia. Se hacen dos solicitudes de calentamiento por operación, seguidas de **20 solicitudes secuenciales** por defecto. Puedes usar de 10 a 50 muestras.

- **Media** es el promedio de las muestras. **P95** es el valor del rango `ceil(0,95 × número de muestras)` después de ordenar de menor a mayor. **Máximo** es la solicitud más lenta.
- El tiempo incluye ida y vuelta por el Gateway y recepción de la respuesta HTTP completa. El documento usa **menos de 500 ms** para el inicio de sesión (páginas 47–48). Si alguna muestra de login llega a 500 ms, la tabla marca **Revisar login**. Las demás operaciones se registran como línea base.
- Para comparar dos ejecuciones, guarda el número de muestras, el commit y las condiciones de tu equipo. Los resultados representan una medición local secuencial.

Si ves un error HTTP o una comprobación fallida, conserva la línea del error y revisa la consola del servicio correspondiente en IntelliJ. Si se indica una cuenta temporal pendiente de desactivación, conserva su identificador para revisarla desde Administración. Al finalizar, registra la fecha, el commit, los códigos de la prueba, las comprobaciones fallidas y el resumen de latencias.
