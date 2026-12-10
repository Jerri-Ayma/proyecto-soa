param(
    [ValidateRange(1, [long]::MaxValue)][long]$PacienteId = 1,
    [string]$CitasUrl = 'http://127.0.0.1:8090/api/v1',
    [Parameter(Mandatory)][string]$Token
)

$ErrorActionPreference = 'Stop'

function Invoke-CitasApi {
    param([string]$Method, [string]$Path, [int]$ExpectedStatus, [hashtable]$Body)

    $request = @{
        Method = $Method
        Uri = "$CitasUrl$Path"
        UseBasicParsing = $true
        Headers = @{ Authorization = "Bearer $Token" }
    }
    if ($null -ne $Body) {
        $request.ContentType = 'application/json'
        $request.Body = ConvertTo-Json -InputObject $Body -Depth 4 -Compress
    }
    try {
        $response = Invoke-WebRequest @request
        $status = [int]$response.StatusCode
    } catch {
        if ($null -eq $_.Exception.Response) { throw }
        $status = [int]$_.Exception.Response.StatusCode
        if ($status -ne $ExpectedStatus) {
            throw "$Method $Path devolvio $status; se esperaba $ExpectedStatus. $($_.ErrorDetails.Message)"
        }
    }
    if ($status -ne $ExpectedStatus) {
        throw "$Method $Path devolvio $status; se esperaba $ExpectedStatus."
    }
    Write-Host "$Method $Path -> $status"
    if ($null -ne $response -and $response.Content) {
        $datos = ConvertFrom-Json -InputObject $response.Content
        foreach ($dato in $datos) { $dato }
    }
}

$lima = [TimeZoneInfo]::FindSystemTimeZoneById('SA Pacific Standard Time')
$fecha = [TimeZoneInfo]::ConvertTimeFromUtc([datetime]::UtcNow, $lima).Date.AddDays(1)
while ($fecha.DayOfWeek -in @('Saturday', 'Sunday')) {
    $fecha = $fecha.AddDays(1)
}
$dia = $fecha.ToString('yyyy-MM-dd')
$especialidades = @(Invoke-CitasApi GET '/especialidades' 200)
$especialidad = $especialidades | Where-Object { $_.nombre -eq 'Medicina General' } | Select-Object -First 1
if (-not $especialidad) { throw 'No se encontro Medicina General en el catalogo.' }
$especialidadId = $especialidad.id
$disponibilidad = "/citas/disponibilidad?especialidadId=$especialidadId&fecha=$dia"
$horas = @(Invoke-CitasApi GET $disponibilidad 200)
if ($horas.Count -lt 2) { throw 'La fecha de prueba debe tener dos turnos libres.' }

$primero = @{ especialidadId = $especialidadId; fecha = $dia; hora = $horas[0] }
$segundo = @{ especialidadId = $especialidadId; fecha = $dia; hora = $horas[1] }
$solicitud = @{ pacienteId = $PacienteId; turno = $primero }
$cita = Invoke-CitasApi POST '/citas' 201 $solicitud
$ruta = "/citas/$($cita.id)"
try {
    $duplicado = Invoke-CitasApi POST '/citas' 409 $solicitud
    $libres = @(Invoke-CitasApi GET $disponibilidad 200)
    if ($horas[0] -in $libres) { throw 'El primer turno sigue disponible despues de reservar.' }

    $detalle = Invoke-CitasApi GET $ruta 200
    if ($detalle.pacienteId -ne $PacienteId -or $detalle.codigoReserva -ne "CITA-$($cita.id)") {
        throw 'La cita consultada no coincide con la reserva.'
    }
    $historial = @(Invoke-CitasApi GET "/citas/paciente/$PacienteId" 200)
    if ($cita.id -notin $historial.id) { throw 'La cita no aparece en la lista del paciente.' }

    $cambio = Invoke-CitasApi PUT $ruta 200 $segundo
    $libres = @(Invoke-CitasApi GET $disponibilidad 200)
    if ($horas[0] -notin $libres -or $horas[1] -in $libres) {
        throw 'La reprogramacion no actualizo correctamente la disponibilidad.'
    }
} finally {
    Invoke-CitasApi DELETE $ruta 204 | Out-Null
}
$detalle = Invoke-CitasApi GET $ruta 200
$libres = @(Invoke-CitasApi GET $disponibilidad 200)
if ($detalle.estado -ne 'CANCELADA' -or $horas[1] -notin $libres) {
    throw 'La cancelacion no libero el segundo turno.'
}
Write-Host "Flujo validado. La cita de prueba $($cita.codigoReserva) quedo cancelada."
