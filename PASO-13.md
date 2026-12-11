# Paso 13 · Puesta en marcha progresiva

La página 45 del documento propone habilitar los módulos por etapas y monitorear las incidencias. Esta guía aplica ese plan al piloto local en Windows, con PostgreSQL, IntelliJ y datos ficticios.

## Arranque y comprobación por etapa

Inicia PostgreSQL y ejecuta los servicios de cada fila en el orden indicado. Espera `Started …` en IntelliJ y deja en ejecución las aplicaciones de las etapas anteriores.

| Etapa | Qué iniciar | Qué comprobar para avanzar |
| --- | --- | --- |
| **Admisión** | Pacientes (8080), Citas (8081), Autenticación (8082), Gateway (8090) y portal (5173). | Iniciar sesión, registrar un paciente ficticio y reservar un turno. Anota el código `CITA-…`. |
| **Atención** | Caja (8085) y Clínica (8083). | Verificar que la cita comienza pendiente de pago, cobrarla en Caja y guardar la consulta. Debe quedar atendida y pagada. Emite una receta de prueba. |
| **Farmacia** | Farmacia (8084) y Notificaciones (8086). | Abrir la receta desde **Avisos**, consultar el correo de prueba y dispensar con inventario ficticio. Comprueba el saldo restante. |

Para abrir el portal en desarrollo, ejecuta `npm.cmd run dev` desde `frontend`.

## Monitoreo local

Desde la raíz del repositorio, ejecuta una comprobación de disponibilidad al terminar cada etapa.

```powershell
powershell.exe -NoProfile -File .\comprobar-arranque.ps1 -Etapa Admision
powershell.exe -NoProfile -File .\comprobar-arranque.ps1 -Etapa Atencion
powershell.exe -NoProfile -File .\comprobar-arranque.ps1 -Etapa Farmacia -Rondas 5 -IntervaloSegundos 10
```

Si Windows bloquea el script por su política de ejecución, usa el mismo comando con `-ExecutionPolicy Bypass` después de `-NoProfile`.

Las comprobaciones solo se conectan a `127.0.0.1`. Un **401 esperado** confirma que el servicio HTTP responde y exige autenticación. Para PostgreSQL se comprueba la conexión TCP. Las operaciones con sesión, la conexión real a la base y los tiempos de respuesta se comprueban con `probar-integracion.ps1`, descrito en el [paso 11](PASO-11.md). Si usas puertos distintos, indica `-PuertoBase` para el primer servicio Java, `-PuertoPostgres` y `-PuertoPortal`. Los demás puertos Java conservan sus desplazamientos respecto a `-PuertoBase`.

## Registro de incidencias

Si una comprobación falla, anota la hora, la etapa, el servicio, el síntoma y la acción tomada. Corrige la causa, repite la comprobación de la etapa y vuelve a abrir el registro de prueba que estabas usando antes de continuar.

| Hora | Etapa y servicio | Incidencia | Acción | Resultado |
| --- | --- | --- | --- | --- |
| | | | | |
