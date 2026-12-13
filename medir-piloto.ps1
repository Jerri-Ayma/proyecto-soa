[CmdletBinding()]
param(
    [Parameter(Mandatory)][string]$MuestrasCsv
)

$ErrorActionPreference = 'Stop'
$muestras = @(Import-Csv -LiteralPath $MuestrasCsv -Encoding UTF8)
if ($muestras.Count -eq 0) { throw 'El CSV debe contener al menos una muestra.' }
$cultura = [Globalization.CultureInfo]::InvariantCulture
$registros = [Collections.Generic.List[object]]::new()
$agenda = [Collections.Generic.List[object]]::new()

for ($i = 0; $i -lt $muestras.Count; $i++) {
    $fila = $muestras[$i]
    $dia = [datetime]::MinValue
    $segundos = 0.0
    $fechaValida = [datetime]::TryParseExact($fila.Fecha, 'yyyy-MM-dd', $cultura,
        [Globalization.DateTimeStyles]::None, [ref]$dia)
    $tiempoValido = [double]::TryParse($fila.Segundos, [Globalization.NumberStyles]::AllowDecimalPoint,
        $cultura, [ref]$segundos)
    if (-not $fechaValida -or -not $tiempoValido -or $segundos -lt 0 -or
        [double]::IsNaN($segundos) -or [double]::IsInfinity($segundos)) {
        throw "Fila $($i + 2): fecha o duracion invalida."
    }
    switch ($fila.Operacion) {
        'Registro' {
            if ($fila.Resultado -notin 'Creado', 'Duplicado' -or
                ($fila.Resultado -eq 'Creado' -and $fila.Coincide -notin 'Si', 'No')) {
                throw "Fila $($i + 2): registra Creado o Duplicado, y Si o No para una ficha creada."
            }
            $registros.Add([pscustomobject]@{ Fecha = $dia; Segundos = $segundos; Resultado = $fila.Resultado; Coincide = $fila.Coincide })
        }
        'Agendamiento' {
            if ($fila.Resultado -notin 'Reservado', 'NoDisponible') {
                throw "Fila $($i + 2): registra Reservado o NoDisponible."
            }
            $agenda.Add([pscustomobject]@{ Segundos = $segundos; Resultado = $fila.Resultado })
        }
        default { throw "Fila $($i + 2): operacion invalida." }
    }
}

function New-Indicador([string]$Indicador, [int]$Muestras, $Valor, [string]$Unidad) {
    [pscustomobject]@{ Indicador = $Indicador; Muestras = $Muestras; Valor = $Valor; Unidad = $Unidad }
}

function Get-Porcentaje([int]$Numerador, [int]$Total) {
    if ($Total -gt 0) { [math]::Round(100 * $Numerador / $Total, 2) }
}

function Get-Promedio($Registros) {
    if ($Registros.Count -gt 0) {
        [math]::Round(($Registros | Measure-Object -Property Segundos -Average).Average, 2)
    }
}

$creados = @($registros | Where-Object Resultado -eq 'Creado')
$confirmados = @($agenda | Where-Object Resultado -eq 'Reservado')
$duplicados = @($registros | Where-Object Resultado -eq 'Duplicado')
$correctos = @($creados | Where-Object Coincide -eq 'Si')

New-Indicador 'Tiempo de registro' $creados.Count (Get-Promedio $creados) 's'
New-Indicador 'Tiempo de agendamiento' $confirmados.Count (Get-Promedio $confirmados) 's'
New-Indicador 'Intentos de alta duplicada' $registros.Count (Get-Porcentaje $duplicados.Count $registros.Count) '%'
New-Indicador 'Exactitud de fichas frente a datos de prueba' $creados.Count (Get-Porcentaje $correctos.Count $creados.Count) '%'
New-Indicador 'Disponibilidad solicitada' $agenda.Count (Get-Porcentaje $confirmados.Count $agenda.Count) '%'

$registros | Group-Object Fecha | Sort-Object Name | ForEach-Object {
    $fecha = $_.Group[0].Fecha.ToString('yyyy-MM-dd', $cultura)
    $altas = @($_.Group | Where-Object Resultado -eq 'Creado').Count
    New-Indicador "Altas observadas el $fecha" $_.Count $altas 'fichas'
}
