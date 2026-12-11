[CmdletBinding()]
param(
    [ValidateSet('Admision', 'Atencion', 'Farmacia')][string]$Etapa = 'Farmacia',
    [ValidateRange(1, 65525)][int]$PuertoBase = 8080,
    [ValidateRange(1, 65535)][int]$PuertoPostgres = 5432,
    [ValidateRange(1, 65535)][int]$PuertoPortal = 5173,
    [ValidateRange(1, 30)][int]$Rondas = 1,
    [ValidateRange(1, 60)][int]$IntervaloSegundos = 10
)

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Net.Http

$handler = [System.Net.Http.HttpClientHandler]::new()
$handler.AllowAutoRedirect = $false
$handler.UseProxy = $false
$cliente = [System.Net.Http.HttpClient]::new($handler)
$cliente.Timeout = [TimeSpan]::FromSeconds(3)

function Test-Postgres {
    param([int]$Puerto)
    $tcp = [System.Net.Sockets.TcpClient]::new()
    try {
        $conexion = $tcp.ConnectAsync('127.0.0.1', $Puerto)
        if (-not $conexion.Wait(2000)) { return 'Sin respuesta TCP' }
        return 'TCP disponible'
    } catch {
        return 'Sin respuesta TCP'
    } finally {
        $tcp.Dispose()
    }
}

function Test-Servicio {
    param([string]$Nombre, [int]$Puerto, [string]$Ruta, [int]$Esperado)

    $detalle = 'Sin respuesta HTTP'
    $correcto = $false
    $respuesta = $null
    try {
        $respuesta = $cliente.GetAsync("http://127.0.0.1:$Puerto$Ruta").GetAwaiter().GetResult()
        $codigo = [int]$respuesta.StatusCode
        $detalle = "HTTP $codigo (esperado $Esperado)"
        $correcto = $codigo -eq $Esperado
        if ($Nombre -eq 'Portal' -and $correcto) {
            $html = $respuesta.Content.ReadAsStringAsync().GetAwaiter().GetResult()
            $correcto = $html.Contains('id="root"')
            if (-not $correcto) { $detalle = 'HTTP 200 sin el contenedor del portal' }
        }
    } catch {
        $detalle = 'Sin respuesta HTTP'
    } finally {
        if ($respuesta) { $respuesta.Dispose() }
    }

    [pscustomobject]@{ Servicio = $Nombre; Puerto = $Puerto; Correcto = $correcto; Resultado = $detalle }
}

$servicios = @(
    @{ Nombre = 'Pacientes'; Puerto = $PuertoBase; Ruta = '/api/v1/pacientes/buscar?dni=00000000'; Esperado = 401 }
    @{ Nombre = 'Citas'; Puerto = ($PuertoBase + 1); Ruta = '/api/v1/especialidades'; Esperado = 401 }
    @{ Nombre = 'Autenticacion'; Puerto = ($PuertoBase + 2); Ruta = '/.well-known/jwks.json'; Esperado = 200 }
    @{ Nombre = 'Gateway'; Puerto = ($PuertoBase + 10); Ruta = '/api/v1/especialidades'; Esperado = 401 }
    @{ Nombre = 'Portal'; Puerto = $PuertoPortal; Ruta = '/'; Esperado = 200 }
)
if ($Etapa -in @('Atencion', 'Farmacia')) {
    $servicios += @(
        @{ Nombre = 'Caja'; Puerto = ($PuertoBase + 5); Ruta = '/api/v1/caja/comprobantes'; Esperado = 401 }
        @{ Nombre = 'Clinica'; Puerto = ($PuertoBase + 3); Ruta = '/api/v1/historias/paciente/1'; Esperado = 401 }
    )
}
if ($Etapa -eq 'Farmacia') {
    $servicios += @(
        @{ Nombre = 'Farmacia'; Puerto = ($PuertoBase + 4); Ruta = '/api/v1/farmacia/dispensaciones'; Esperado = 401 }
        @{ Nombre = 'Notificaciones'; Puerto = ($PuertoBase + 6); Ruta = '/api/v1/notificaciones/correos'; Esperado = 401 }
    )
}

$fallos = 0
try {
    for ($ronda = 1; $ronda -le $Rondas; $ronda++) {
        Write-Output ("{0} | {1} | ronda {2}/{3}" -f (Get-Date -Format 'yyyy-MM-dd HH:mm:ss zzz'), $Etapa, $ronda, $Rondas)
        $resultadoDb = Test-Postgres -Puerto $PuertoPostgres
        $resultados = @(
            [pscustomobject]@{ Servicio = 'PostgreSQL'; Puerto = $PuertoPostgres
                Correcto = ($resultadoDb -eq 'TCP disponible'); Resultado = $resultadoDb }
            foreach ($servicio in $servicios) { Test-Servicio @servicio }
        )
        $fallos += @($resultados | Where-Object { -not $_.Correcto }).Count
        $resultados | Format-Table Servicio, Puerto, Correcto, Resultado -AutoSize | Out-String | Write-Output
        if ($ronda -lt $Rondas) { Start-Sleep -Seconds $IntervaloSegundos }
    }
} finally {
    $cliente.Dispose()
}

if ($fallos -gt 0) { throw "Se detectaron $fallos comprobaciones fallidas. Revisa los servicios de la tabla." }
Write-Output "Disponibilidad verificada en $Rondas ronda(s)."
