param(
    [ValidateRange(1, [long]::MaxValue)][long]$PacienteId = 1,
    [string]$Administrador = 'admin',
    [string]$GatewayUrl = 'http://127.0.0.1:8090/api/v1'
)

$ErrorActionPreference = 'Stop'

function Invoke-Acceso {
    param([string]$Method, [string]$Path, [int]$ExpectedStatus, [string]$Token, [hashtable]$Body)

    $request = @{
        Method = $Method
        Uri = "$GatewayUrl$Path"
        UseBasicParsing = $true
    }
    if ($Token) { $request.Headers = @{ Authorization = "Bearer $Token" } }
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
        if ($status -ne $ExpectedStatus) { throw }
    }
    if ($status -ne $ExpectedStatus) {
        throw "$Method $Path devolvio $status. Se esperaba $ExpectedStatus."
    }
    Write-Host "$Method $Path -> $status"
    if ($null -ne $response -and $response.Content) {
        $datos = ConvertFrom-Json -InputObject $response.Content
        foreach ($dato in $datos) { $dato }
    }
}

$clave = Read-Host "Clave de $Administrador" -AsSecureString
$credencial = [System.Management.Automation.PSCredential]::new($Administrador, $clave)
$admin = Invoke-Acceso POST '/auth/login' 200 -Body @{
    usuario = $Administrador
    clave = $credencial.GetNetworkCredential().Password
}
if ($admin.rol -ne 'ADMIN') { throw 'La cuenta usada para la prueba debe ser administradora.' }
$tokenAdmin = $admin.accessToken

Invoke-Acceso GET "/pacientes/$PacienteId" 401 | Out-Null
Invoke-Acceso GET "/pacientes/$PacienteId" 401 -Token 'token-invalido' | Out-Null
Invoke-Acceso GET "/pacientes/$PacienteId" 200 -Token $tokenAdmin | Out-Null
Invoke-Acceso GET '/usuarios' 200 -Token $tokenAdmin | Out-Null

$sufijo = [guid]::NewGuid().ToString('N')
$cuenta = @{ usuario = "demo.$sufijo"; clave = [guid]::NewGuid().ToString('N'); rol = 'RECEPCION' }
$nueva = Invoke-Acceso POST '/usuarios' 201 -Token $tokenAdmin -Body $cuenta
try {
    $datosLogin = @{ usuario = $cuenta.usuario; clave = $cuenta.clave }
    $recepcion = Invoke-Acceso POST '/auth/login' 200 -Body $datosLogin
    $tokenRecepcion = $recepcion.accessToken
    Invoke-Acceso GET '/usuarios' 403 -Token $tokenRecepcion | Out-Null
    Invoke-Acceso GET "/pacientes/$PacienteId" 200 -Token $tokenRecepcion | Out-Null
    & (Join-Path (Split-Path -Parent $PSScriptRoot) 'servicios/citas/probar-citas.ps1') -PacienteId $PacienteId -CitasUrl $GatewayUrl -Token $tokenRecepcion
} finally {
    Invoke-Acceso PATCH "/usuarios/$($nueva.id)/estado" 200 -Token $tokenAdmin -Body @{ activo = $false } | Out-Null
}
Invoke-Acceso POST '/auth/login' 401 -Body $datosLogin | Out-Null
Write-Host 'Flujo de acceso validado.'
