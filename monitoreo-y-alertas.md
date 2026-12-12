# Monitoreo y alertas de acceso

En **Administración → Monitoreo** puedes ver si los servicios responden, la latencia y los errores de las solicitudes que pasaron por el Gateway, y un registro de rechazos recientes.

| Medida | Cómo leerla |
| --- | --- |
| Estado HTTP | Las sondas consultan los servicios directamente cada cinco segundos, más el tiempo que tome la respuesta. Un HTTP 401 o 403 esperado confirma que el servicio HTTP responde. La sonda no valida la base de datos ni un flujo completo. |
| Tráfico | Ventana móvil de cinco minutos, con latencia media y máxima, solicitudes y errores HTTP. Las consultas exitosas al panel y las sondas quedan fuera del tráfico. |
| Alerta | Se activa con tres respuestas HTTP 401 o 403 en 60 segundos. El panel muestra los últimos 20 rechazos de la ventana, con hora, servicio y código HTTP. |

El Gateway conserva las mediciones en memoria. El panel empieza con una ventana vacía tras reiniciarlo. Los registros del panel contienen códigos y tiempos, sin contraseñas, tokens, cuerpos ni datos clínicos.

## Prueba local

1. Detén **GatewayApplication**. En IntelliJ, ejecuta **Maven → gateway → Lifecycle → compile** y vuelve a iniciar el servicio. Recarga el portal y entra como **Administración → Monitoreo**.
2. Mantén el panel abierto y detén **FarmaciaApplication** en IntelliJ. En unos segundos, la fila de Farmacia debe mostrar **Sin respuesta**. Vuelve a iniciarla y comprueba que regrese a **Responde**.
3. Abre **Reportes** y vuelve a **Monitoreo**. Comprueba que haya solicitudes y latencia registrada para **Citas**.
4. En PowerShell, ejecuta este bloque con tu cuenta de **Recepción**. Las tres consultas de lectura intentan acceder a una ruta reservada a Administración.

```powershell
$base = 'http://127.0.0.1:8090/api/v1'
$cuenta = Get-Credential -Message 'Escribe las credenciales de Recepción'
$datos = @{
    usuario = $cuenta.UserName
    clave = $cuenta.GetNetworkCredential().Password
} | ConvertTo-Json
$sesion = Invoke-RestMethod -Method Post -Uri "$base/auth/login" -ContentType 'application/json' -Body $datos
$cabeceras = @{ Authorization = "Bearer $($sesion.accessToken)" }
1..3 | ForEach-Object {
    try {
        Invoke-WebRequest -Uri "$base/usuarios" -Headers $cabeceras -UseBasicParsing | Out-Null
    } catch {
        if (-not $_.Exception.Response) { throw }
        [int]$_.Exception.Response.StatusCode
    }
}
```

Debes ver tres respuestas `403`. Vuelve al panel como Administrador y pulsa **Actualizar** si hace falta. La alerta permanece visible mientras la ventana de 60 segundos contenga al menos tres rechazos.
