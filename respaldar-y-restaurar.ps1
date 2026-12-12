[CmdletBinding()]
param(
    [Parameter(Mandatory)][ValidatePattern('^[a-z][a-z0-9_]{0,62}$')][string]$BaseOrigen,
    [Parameter(Mandatory)][ValidatePattern('^[a-z][a-z0-9_]{0,62}$')][string]$BaseRestaurada,
    [Parameter(Mandatory)][string]$Archivo,
    [ValidateRange(1, 65535)][int]$Puerto = 5432,
    [ValidateNotNullOrEmpty()][string]$Usuario = 'solidaridad',
    [string]$PostgresBin = 'C:\Program Files\PostgreSQL\19\bin'
)

$ErrorActionPreference = 'Stop'
if ($BaseOrigen -eq $BaseRestaurada) { throw 'La base restaurada debe tener un nombre nuevo.' }
$archivoFinal = $ExecutionContext.SessionState.Path.GetUnresolvedProviderPathFromPSPath($Archivo)
if (Test-Path -LiteralPath $archivoFinal) { throw 'Ya existe un archivo en la ruta indicada.' }
if (-not (Test-Path -LiteralPath (Split-Path -Parent $archivoFinal) -PathType Container)) {
    throw 'La carpeta del respaldo debe existir.'
}

$pgDump = Join-Path $PostgresBin 'pg_dump.exe'
$crearBase = Join-Path $PostgresBin 'createdb.exe'
$pgRestore = Join-Path $PostgresBin 'pg_restore.exe'
foreach ($programa in @($pgDump, $crearBase, $pgRestore)) {
    if (-not (Test-Path -LiteralPath $programa -PathType Leaf)) { throw "No se encontro $programa." }
}

$conexion = @('--host', '127.0.0.1', '--port', "$Puerto", '--username', $Usuario)
$archivoTemporal = $archivoFinal + '.' + [guid]::NewGuid().ToString('N') + '.tmp'
try {
    & $pgDump @conexion --format=custom --file $archivoTemporal --dbname $BaseOrigen
    if ($LASTEXITCODE -ne 0) { throw 'pg_dump no pudo generar el respaldo.' }
    [System.IO.File]::Move($archivoTemporal, $archivoFinal)
} finally {
    if (Test-Path -LiteralPath $archivoTemporal -PathType Leaf) {
        Remove-Item -LiteralPath $archivoTemporal
    }
}
Write-Host "Respaldo creado en $archivoFinal"

& $crearBase @conexion --template template0 -- $BaseRestaurada
if ($LASTEXITCODE -ne 0) { throw 'No se pudo crear la base de prueba. El respaldo se conserva.' }

& $pgRestore @conexion --dbname $BaseRestaurada --no-owner --no-privileges --single-transaction --exit-on-error -- $archivoFinal
if ($LASTEXITCODE -ne 0) { throw 'La restauracion fallo. El respaldo se conserva y la base de prueba queda disponible para revision.' }
Write-Host "Respaldo restaurado en $BaseRestaurada"
