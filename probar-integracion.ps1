[CmdletBinding()]
param(
    [ValidateRange(1, 65535)][int]$PuertoGateway = 8090,
    [ValidateRange(10, 50)][int]$Muestras = 20,
    [System.Management.Automation.PSCredential]$CredencialAdmin,
    [string]$ReporteCsv
)

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Net.Http

if (-not $CredencialAdmin) {
    $usuarioAdmin = Read-Host 'Usuario administrador (Enter para admin)'
    if (-not $usuarioAdmin) { $usuarioAdmin = 'admin' }
    $CredencialAdmin = [pscredential]::new($usuarioAdmin, (Read-Host "Clave de $usuarioAdmin" -AsSecureString))
}

$base = "http://127.0.0.1:$PuertoGateway/api/v1"
$handler = [System.Net.Http.HttpClientHandler]::new()
$handler.AllowAutoRedirect = $false
$handler.UseProxy = $false
$cliente = [System.Net.Http.HttpClient]::new($handler)
$cliente.Timeout = [TimeSpan]::FromSeconds(10)
$opcionesJson = @{}
if ((Get-Command ConvertFrom-Json).Parameters.ContainsKey('DateKind')) { $opcionesJson.DateKind = 'String' }

function Invoke-Prueba {
    param([string]$Metodo, [string]$Ruta, [int[]]$Esperado, [string]$Token, [hashtable]$Cuerpo, [switch]$Silencio)

    $peticion = [System.Net.Http.HttpRequestMessage]::new([System.Net.Http.HttpMethod]::new($Metodo), "$base$Ruta")
    $respuesta = $null
    try {
        if ($Token) {
            $peticion.Headers.Authorization = [System.Net.Http.Headers.AuthenticationHeaderValue]::new('Bearer', $Token)
        }
        if ($null -ne $Cuerpo) {
            $json = ConvertTo-Json -InputObject $Cuerpo -Depth 6 -Compress
            $peticion.Content = [System.Net.Http.StringContent]::new($json, [Text.Encoding]::UTF8, 'application/json')
        }
        $reloj = [Diagnostics.Stopwatch]::StartNew()
        try {
            $respuesta = $cliente.SendAsync($peticion).GetAwaiter().GetResult()
        } catch {
            throw "$Metodo $Ruta no respondio. Comprueba Gateway en $base y los servicios en IntelliJ."
        }
        $reloj.Stop()
        $codigo = [int]$respuesta.StatusCode
        if ($codigo -notin $Esperado) {
            throw "$Metodo $Ruta devolvio HTTP $codigo; se esperaba $($Esperado -join ' o ')."
        }
        if (-not $Silencio) { Write-Host "$Metodo $Ruta -> $codigo" }
        $tipo = $respuesta.Content.Headers.ContentType.MediaType
        $datos = if ($codigo -lt 300 -and $tipo -eq 'application/pdf') {
            $respuesta.Content.ReadAsByteArrayAsync().GetAwaiter().GetResult()
        } elseif ($codigo -lt 300 -and $codigo -ne 204) {
            $texto = $respuesta.Content.ReadAsStringAsync().GetAwaiter().GetResult()
            if ($texto) { ConvertFrom-Json @opcionesJson -InputObject $texto }
        }
        [pscustomobject]@{
            Codigo = $codigo; Datos = $datos; Ms = $reloj.Elapsed.TotalMilliseconds
            Tipo = $tipo; Disposicion = $respuesta.Content.Headers.ContentDisposition
            NoStore = ($null -ne $respuesta.Headers.CacheControl -and $respuesta.Headers.CacheControl.NoStore)
        }
    } finally {
        if ($respuesta) { $respuesta.Dispose() }
        $peticion.Dispose()
    }
}

function Confirmar([bool]$Condicion, [string]$Detalle) {
    if (-not $Condicion) { throw $Detalle }
}

function Esperar-Proceso([string]$Ruta, [string]$Token, [string]$Tarea, [string]$Resultado) {
    for ($intento = 0; $intento -lt 24; $intento++) {
        $proc = (Invoke-Prueba GET $Ruta 200,404 -Token $Token -Silencio).Datos
        if ($proc -and ([string]$proc.tareaActual) -eq $Tarea -and ([string]$proc.resultado) -eq $Resultado) {
            Confirmar ($proc.etapas.Count -gt 0 -and -not [string]::IsNullOrEmpty($proc.instanciaId)) 'El proceso no tiene etapas o instancia.'
            Write-Host "Proceso verificado: $Ruta ($Tarea$Resultado)"
            return $proc
        }
        Start-Sleep -Milliseconds 350
    }
    throw "El proceso $Ruta no llego al estado esperado ($Tarea$Resultado)."
}

function Buscar-DniLibre([string]$Token) {
    for ($intento = 0; $intento -lt 10; $intento++) {
        $dni = (Get-Random -Minimum 1000000 -Maximum 10000000).ToString('D8')
        $resultado = Invoke-Prueba GET "/pacientes/buscar?dni=$dni" 200,404 -Token $Token -Silencio
        if ($resultado.Codigo -eq 404) { return $dni }
    }
    throw 'No se encontro un DNI de prueba disponible.'
}

function Buscar-Turno([string]$Token) {
    $catalogo = @((Invoke-Prueba GET '/especialidades' 200 -Token $Token).Datos)
    $especialidad = $catalogo | Where-Object nombre -eq 'Medicina General' | Select-Object -First 1
    Confirmar ($null -ne $especialidad) 'No se encontro Medicina General.'
    $lima = [TimeZoneInfo]::FindSystemTimeZoneById('SA Pacific Standard Time')
    $hoy = [TimeZoneInfo]::ConvertTimeFromUtc([datetime]::UtcNow, $lima).Date
    for ($dia = 1; $dia -le 14; $dia++) {
        $fecha = $hoy.AddDays($dia).ToString('yyyy-MM-dd')
        $horas = @((Invoke-Prueba GET "/citas/disponibilidad?especialidadId=$($especialidad.id)&fecha=$fecha" 200 -Token $Token -Silencio).Datos)
        if ($horas.Count -gt 0 -and $horas[0]) {
            return @{ especialidadId = $especialidad.id; fecha = $fecha; hora = $horas[0] }
        }
    }
    throw 'No hay turnos libres de Medicina General en los siguientes 14 dias.'
}

function Esperar-Mensaje([string]$Ruta, [string]$Token, [string]$Asunto, [string]$Destinatario, [long]$IdDistinto = 0) {
    for ($intento = 0; $intento -lt 16; $intento++) {
        $bandeja = (Invoke-Prueba GET $Ruta 200 -Token $Token -Silencio).Datos
        $mensaje = $bandeja | Where-Object { $_.asunto -eq $Asunto -and $_.destinatario -eq $Destinatario -and $_.id -ne $IdDistinto } | Select-Object -First 1
        if ($mensaje) {
            Write-Host "Aviso encontrado: $Asunto"
            return $mensaje
        }
        Start-Sleep -Milliseconds 500
    }
    throw "No aparecio el aviso '$Asunto'. Comprueba NotificacionesApplication."
}

function Medir-Operacion([string]$Nombre, [string]$Metodo, [string]$Ruta, [string]$Token, [hashtable]$Cuerpo) {
    $parametros = @{ Metodo = $Metodo; Ruta = $Ruta; Esperado = 200; Token = $Token; Cuerpo = $Cuerpo; Silencio = $true }
    1..2 | ForEach-Object { Invoke-Prueba @parametros | Out-Null }
    $tiempos = @(1..$Muestras | ForEach-Object { (Invoke-Prueba @parametros).Ms } | Sort-Object)
    $media = ($tiempos | Measure-Object -Average).Average
    $p95 = $tiempos[[int][Math]::Ceiling(0.95 * $tiempos.Count) - 1]
    $maximo = $tiempos[-1]
    [pscustomobject]@{
        FechaUtc = [datetime]::UtcNow.ToString('o')
        Operacion = $Nombre
        Muestras = $tiempos.Count
        MediaMs = [math]::Round($media, 2)
        P95Ms = [math]::Round($p95, 2)
        MaxMs = [math]::Round($maximo, 2)
        Referencia = if ($Nombre -ne 'Inicio de sesion') { 'Linea base' }
            elseif ($maximo -lt 500) { 'Login < 500 ms' } else { 'Revisar login >= 500 ms' }
    }
}

$sufijo = [guid]::NewGuid().ToString('N').Substring(0, 12)
$cuentas = [System.Collections.Generic.List[object]]::new()
$sesiones = @{}
$limpiezaPendiente = [System.Collections.Generic.List[string]]::new()
try {
    Write-Host "Ejecucion $sufijo - datos ficticios"
    $loginAdmin = @{ usuario = $CredencialAdmin.UserName; clave = $CredencialAdmin.GetNetworkCredential().Password }
    $admin = (Invoke-Prueba POST '/auth/login' 200 -Cuerpo $loginAdmin).Datos
    Confirmar ($admin.rol -eq 'ADMIN' -and $admin.tokenType -eq 'Bearer' -and $admin.accessToken -and
        $admin.expiresIn -gt 0) 'Se requiere una sesion de administrador.'
    $sesiones.ADMIN = $admin.accessToken
    Invoke-Prueba GET '/auth/me' 401 | Out-Null
    $perfilAdmin = Invoke-Prueba GET '/auth/me' 200 -Token $sesiones.ADMIN
    Confirmar ($perfilAdmin.NoStore -and $perfilAdmin.Datos.usuario -eq $CredencialAdmin.UserName -and
        $perfilAdmin.Datos.rol -eq 'ADMIN') 'El perfil de Administracion no coincide.'
    $sesionCierre = (Invoke-Prueba POST '/auth/login' 200 -Cuerpo $loginAdmin).Datos
    $renovacion = (Invoke-Prueba POST '/auth/refresh' 200 -Cuerpo @{ refreshToken = $sesionCierre.refreshToken }).Datos
    Confirmar ($renovacion.refreshToken -and $renovacion.refreshToken -ne $sesionCierre.refreshToken -and
        $renovacion.accessToken -ne $sesionCierre.accessToken) 'Los tokens de la sesion no se renovaron.'
    Invoke-Prueba POST '/auth/refresh' 401 -Cuerpo @{ refreshToken = $sesionCierre.refreshToken } | Out-Null
    Invoke-Prueba POST '/auth/logout' 401 | Out-Null
    Invoke-Prueba POST '/auth/logout' 204 -Token $renovacion.accessToken | Out-Null
    Invoke-Prueba POST '/auth/refresh' 401 -Cuerpo @{ refreshToken = $renovacion.refreshToken } | Out-Null
    Invoke-Prueba POST '/auth/login' 401 -Cuerpo @{ usuario = $loginAdmin.usuario; clave = "invalida.$sufijo" } | Out-Null
    Remove-Variable loginAdmin

    foreach ($rol in @('RECEPCION', 'MEDICO', 'CAJA', 'FARMACIA', 'LABORATORIO')) {
        $datosCuenta = @{ usuario = "p11.$($rol.ToLowerInvariant()).$sufijo"; clave = [guid]::NewGuid().ToString('N'); rol = $rol }
        $creada = (Invoke-Prueba POST '/usuarios' 201 -Token $sesiones.ADMIN -Cuerpo $datosCuenta).Datos
        $cuenta = @{ id = $creada.id; usuario = $datosCuenta.usuario; clave = $datosCuenta.clave }
        $cuentas.Add($cuenta)
        $sesion = (Invoke-Prueba POST '/auth/login' 200 -Cuerpo @{ usuario = $cuenta.usuario; clave = $cuenta.clave }).Datos
        Confirmar ($sesion.rol -eq $rol -and $sesion.tokenType -eq 'Bearer' -and $sesion.accessToken -and
            $sesion.expiresIn -gt 0) "La sesion de $rol no coincide."
        $sesiones[$rol] = $sesion.accessToken
        $perfil = Invoke-Prueba GET '/auth/me' 200 -Token $sesiones[$rol]
        Confirmar ($perfil.NoStore -and $perfil.Datos.id -eq $cuenta.id -and
            $perfil.Datos.usuario -eq $cuenta.usuario -and $perfil.Datos.rol -eq $rol -and
            -not $perfil.Datos.PSObject.Properties['claveHash']) "El perfil propio de $rol no coincide."
    }

    Write-Host "`nFUNCIONAMIENTO"
    $recepcion = $sesiones.RECEPCION
    $dni = Buscar-DniLibre $recepcion
    $ficha = @{ dni = $dni; nombres = 'Paciente'; apellidos = "Prueba $sufijo"; correo = "paso11.$sufijo@example.test" }
    $lima = [TimeZoneInfo]::FindSystemTimeZoneById('SA Pacific Standard Time')
    $inicioAdmision = [TimeZoneInfo]::ConvertTimeFromUtc([datetime]::UtcNow, $lima).ToString('yyyy-MM-dd')
    $paciente = (Invoke-Prueba POST '/pacientes' 201 -Token $recepcion -Cuerpo $ficha).Datos
    $padron = (Invoke-Prueba GET '/pacientes?page=0&size=1' 200 -Token $sesiones.ADMIN).Datos
    Confirmar ($padron.size -eq 1 -and $padron.total -ge 1 -and @($padron.resultados).Count -eq 1) 'La pagina no respeta su tamano.'
    Invoke-Prueba GET '/pacientes?page=-1&size=1' 400 -Token $recepcion | Out-Null
    $dniAuxiliar = Buscar-DniLibre $recepcion
    $idAuxiliar = (Invoke-Prueba POST '/pacientes' 201 -Token $recepcion -Cuerpo @{
        dni = $dniAuxiliar; nombres = 'Ficha'; apellidos = 'Temporal'
    }).Datos.id
    $edicion = @{ dni = $dniAuxiliar; nombres = 'Ficha'; apellidos = 'Editada'; telefono = '999000001' }
    $respuestaEditada = (Invoke-Prueba PUT "/pacientes/$idAuxiliar" 200 -Token $recepcion -Cuerpo $edicion).Datos
    $fichaEditada = (Invoke-Prueba GET "/pacientes/$idAuxiliar" 200 -Token $recepcion).Datos
    Confirmar ($respuestaEditada.id -eq $idAuxiliar -and $fichaEditada.id -eq $idAuxiliar -and
        $fichaEditada.dni -eq $dniAuxiliar -and $fichaEditada.apellidos -eq $edicion.apellidos -and
        $fichaEditada.telefono -eq $edicion.telefono) 'La edicion no se guardo en la ficha original.'
    Invoke-Prueba DELETE "/pacientes/$idAuxiliar" 403 -Token $recepcion | Out-Null
    $desactivada = (Invoke-Prueba PATCH "/pacientes/$idAuxiliar/baja" 200 -Token $recepcion).Datos
    Confirmar ($desactivada.accion -eq 'DESACTIVADO' -and -not $desactivada.paciente.activo) 'Recepcion no desactivo la ficha.'
    $eliminada = (Invoke-Prueba DELETE "/pacientes/$idAuxiliar" 200 -Token $sesiones.ADMIN).Datos
    Confirmar ($eliminada.accion -eq 'ELIMINADO') 'Administracion no elimino la ficha sin vinculos.'
    Invoke-Prueba GET "/pacientes/$idAuxiliar" 404 -Token $recepcion | Out-Null
    Write-Host "DNI de prueba: $dni"
    Invoke-Prueba POST '/pacientes' 409 -Token $recepcion -Cuerpo $ficha | Out-Null
    Invoke-Prueba GET '/pacientes/buscar?dni=123' 400 -Token $recepcion | Out-Null
    $busqueda = "/pacientes/buscar?dni=$dni"
    $encontrado = (Invoke-Prueba GET $busqueda 200 -Token $recepcion).Datos
    Confirmar ($encontrado.id -eq $paciente.id -and $encontrado.dni -eq $dni) 'La ficha recuperada no coincide.'
    $turno = Buscar-Turno $recepcion
    $reserva = @{ pacienteId = $paciente.id; turno = $turno }
    $cita = (Invoke-Prueba POST '/citas' 201 -Token $recepcion -Cuerpo $reserva).Datos
    Write-Host "Cita de prueba: $($cita.codigoReserva)"
    $agendaDia = "/citas?fecha=$($turno.fecha)"
    $agendaEspecialidad = "$agendaDia&especialidadId=$($turno.especialidadId)"
    $citasDia = @((Invoke-Prueba GET $agendaDia 200 -Token $recepcion).Datos)
    Confirmar ($cita.id -in $citasDia.id) 'Falta la cita nueva en la agenda del dia.'
    $programadas = @((Invoke-Prueba GET "$agendaEspecialidad&estado=PROGRAMADA" 200 -Token $recepcion).Datos)
    $fila = $programadas | Where-Object id -eq $cita.id
    Confirmar ($fila.codigoReserva -eq $cita.codigoReserva -and $fila.paciente -eq "$($ficha.nombres) $($ficha.apellidos)" -and
        @($programadas | Where-Object { $_.especialidadId -ne $turno.especialidadId -or $_.estado -ne 'PROGRAMADA' }).Count -eq 0) 'Los filtros de agenda no coinciden.'
    $atendidas = @((Invoke-Prueba GET "$agendaEspecialidad&estado=ATENDIDA" 200 -Token $recepcion).Datos)
    Confirmar ($cita.id -notin $atendidas.id) 'La agenda muestra una cita programada como atendida.'
    Invoke-Prueba GET "$agendaDia&estado=INVALIDO" 400 -Token $recepcion | Out-Null
    Invoke-Prueba GET $agendaDia 403 -Token $sesiones.MEDICO | Out-Null
    Invoke-Prueba GET $agendaDia 401 | Out-Null
    Invoke-Prueba POST '/citas' 409 -Token $recepcion -Cuerpo $reserva | Out-Null
    $asuntoReserva = 'Confirmaci' + [char]0x00F3 + "n de reserva $($cita.codigoReserva)"
    $correoReserva = Esperar-Mensaje '/notificaciones/correos' $sesiones.ADMIN $asuntoReserva $ficha.correo
    $rutaReenvio = "/citas/$($cita.id)/confirmacion/reenviar"
    Invoke-Prueba POST $rutaReenvio 401 | Out-Null
    Invoke-Prueba POST $rutaReenvio 403 -Token $sesiones.MEDICO | Out-Null
    $correosReserva = @((Invoke-Prueba GET '/notificaciones/correos' 200 -Token $sesiones.ADMIN).Datos |
        Where-Object { $_.asunto -eq $asuntoReserva -and $_.destinatario -eq $ficha.correo })
    Confirmar ($correosReserva.Count -eq 1) 'La reserva solo debe producir una confirmacion automatica.'
    $encolado = Invoke-Prueba POST $rutaReenvio 202 -Token $recepcion
    Confirmar ($encolado.NoStore -and $encolado.Datos.estado -eq 'ENCOLADA') 'El reenvio no confirmo su estado.'
    $reenvio = Esperar-Mensaje '/notificaciones/correos' $sesiones.ADMIN $asuntoReserva $ficha.correo $correoReserva.id
    $fechaCorreo = [datetime]::ParseExact($turno.fecha, 'yyyy-MM-dd', [Globalization.CultureInfo]::InvariantCulture).ToString('dd/MM/yyyy')
    Confirmar ($reenvio.referenciaId -eq $cita.id -and $correoReserva.referenciaId -eq $cita.id -and
        $reenvio.contenido -like "*$fechaCorreo*$($turno.hora.Substring(0,5))*" -and
        $reenvio.contenido -eq $correoReserva.contenido) 'El reenvio no conserva los datos de la cita.'

    Confirmar ($cita.estado -eq 'PROGRAMADA' -and $cita.pagoRegistrado -eq $false) 'La cita nueva debe quedar pendiente de pago.'
    $rutaProceso = "/procesos/citas/$($cita.id)"
    $procesoCita = Esperar-Proceso $rutaProceso $sesiones.ADMIN 'caja' ''

    $historia = "/historias/paciente/$($paciente.id)"
    $inicio = $cita.inicio
    if ($inicio -is [datetime]) { $inicio = $inicio.ToString("yyyy-MM-dd'T'HH:mm:ss") }
    $consultaDatos = @{
        citaId = $cita.id; especialidadId = $cita.especialidadId; inicioCita = $inicio
        motivo = 'Consulta ficticia'; diagnostico = 'Resultado de prueba integral'
    }
    Invoke-Prueba POST "$historia/consultas" 409 -Token $sesiones.MEDICO -Cuerpo $consultaDatos | Out-Null
    $antes = (Invoke-Prueba GET $historia 200 -Token $sesiones.MEDICO).Datos
    Confirmar (-not $antes.consultas) 'Se guardo una consulta pese a faltar el pago.'

    $rutaCaja = "/caja/citas/$($cita.id)"
    $cotizacion = (Invoke-Prueba GET $rutaCaja 200 -Token $sesiones.CAJA).Datos
    Confirmar ($cotizacion.cita.id -eq $cita.id -and $cotizacion.cita.tarifa -gt 0) 'Cotizacion incorrecta.'
    $pago = @{ metodo = 'EFECTIVO'; tipo = 'BOLETA'; especialidadId = $cita.especialidadId
        inicioCita = $inicio; importeEsperado = $cotizacion.cita.tarifa }
    $comprobante = (Invoke-Prueba POST "$rutaCaja/pagos" 201 -Token $sesiones.CAJA -Cuerpo $pago).Datos
    Write-Host "Comprobante de prueba: $($comprobante.codigo)"
    Invoke-Prueba POST "$rutaCaja/pagos" 409 -Token $sesiones.CAJA -Cuerpo $pago | Out-Null
    $reabierto = (Invoke-Prueba GET "/caja/comprobantes/$($comprobante.id)" 200 -Token $sesiones.CAJA).Datos
    Confirmar ($reabierto.citaId -eq $cita.id -and $reabierto.importe -eq $cotizacion.cita.tarifa -and $reabierto.codigo -eq $comprobante.codigo) 'El comprobante recuperado no coincide.'
    $procesoPagado = Esperar-Proceso $rutaProceso $sesiones.ADMIN 'medico' ''
    Confirmar ($procesoPagado.instanciaId -eq $procesoCita.instanciaId) 'El pago debe avanzar la misma instancia BPM.'

    $rutaFactura = "/procesos/comprobantes/$($comprobante.id)"
    $facturaEmitida = Esperar-Proceso $rutaFactura $sesiones.ADMIN 'liquidacion' ''
    $motivo = @{ motivo = 'Anulacion de prueba integral' }
    $rutaAnulacion = "/caja/comprobantes/$($comprobante.id)/anulacion"
    Invoke-Prueba PATCH $rutaAnulacion 403 -Token $recepcion -Cuerpo $motivo | Out-Null
    $anulado = (Invoke-Prueba PATCH $rutaAnulacion 200 -Token $sesiones.CAJA -Cuerpo $motivo).Datos
    Confirmar ($anulado.estado -eq 'ANULADO' -and $anulado.codigo -eq $comprobante.codigo -and
        $anulado.anuladoPor -and $anulado.anuladoEn -and $anulado.motivoAnulacion -eq $motivo.motivo) 'La anulacion no conserva su trazabilidad.'
    $facturaAnulada = Esperar-Proceso $rutaFactura $sesiones.ADMIN '' 'ANULADO'
    Confirmar ($facturaEmitida.instanciaId -eq $facturaAnulada.instanciaId) 'La anulacion debe cerrar la misma instancia de facturacion.'
    $vueltaACaja = Esperar-Proceso $rutaProceso $sesiones.ADMIN 'caja' ''
    Confirmar ($vueltaACaja.instanciaId -eq $procesoCita.instanciaId) 'La misma instancia de atencion debe volver a Caja.'
    $pendientePago = (Invoke-Prueba GET $rutaCaja 200 -Token $sesiones.CAJA).Datos
    Confirmar ($null -eq $pendientePago.comprobante -and $pendientePago.cita.compensacionPendiente -eq $false) 'La compensacion de la cita no se completo.'
    Invoke-Prueba POST "$historia/consultas" 409 -Token $sesiones.MEDICO -Cuerpo $consultaDatos | Out-Null
    $nuevoPago = (Invoke-Prueba POST "$rutaCaja/pagos" 201 -Token $sesiones.CAJA -Cuerpo $pago).Datos
    Confirmar ($nuevoPago.codigo -ne $comprobante.codigo) 'El nuevo cobro debe emitir otro comprobante.'
    Invoke-Prueba PATCH $rutaAnulacion 409 -Token $sesiones.CAJA -Cuerpo $motivo | Out-Null
    $vigente = (Invoke-Prueba GET $rutaCaja 200 -Token $sesiones.CAJA).Datos
    Confirmar ($vigente.comprobante.id -eq $nuevoPago.id -and $vigente.cita.compensacionPendiente -eq $false) 'Repetir la anulacion afecto un cobro posterior.'
    Esperar-Proceso $rutaProceso $sesiones.ADMIN 'medico' '' | Out-Null

    $consulta = (Invoke-Prueba POST "$historia/consultas" 201 -Token $sesiones.MEDICO -Cuerpo $consultaDatos).Datos
    $procesoAtendido = Esperar-Proceso $rutaProceso $sesiones.ADMIN '' 'ATENDIDA'
    Confirmar ($procesoAtendido.instanciaId -eq $procesoCita.instanciaId -and
        @($procesoAtendido.etapas | Where-Object { $_.iniciadaEn -and $_.finalizadaEn -and $null -ne $_.duracionMs }).Count -eq 3) 'La atencion no cerro las tres etapas.'
    Esperar-Proceso "/procesos/comprobantes/$($nuevoPago.id)" $sesiones.ADMIN '' 'VIGENTE' | Out-Null
    Invoke-Prueba PATCH "/caja/comprobantes/$($nuevoPago.id)/anulacion" 409 -Token $sesiones.CAJA -Cuerpo $motivo | Out-Null
    $rutaPdf = "/caja/comprobantes/$($nuevoPago.id)/pdf"
    Invoke-Prueba GET $rutaPdf 403 -Token $recepcion | Out-Null
    $pdf = Invoke-Prueba GET $rutaPdf 200 -Token $sesiones.CAJA
    Confirmar ($pdf.Tipo -eq 'application/pdf' -and $pdf.NoStore -and $pdf.Disposicion.FileName -eq "$($nuevoPago.codigo).pdf" -and
        [Text.Encoding]::ASCII.GetString([byte[]]$pdf.Datos, 0, 5) -eq '%PDF-') 'La descarga del comprobante no es un PDF.'
    $agenda = "/citas/paciente/$($paciente.id)"
    $detalleConsulta = "$historia/consultas/$($consulta.id)"
    $atendida = (Invoke-Prueba GET $agenda 200 -Token $recepcion).Datos | Where-Object id -eq $cita.id
    Confirmar ($consulta.citaId -eq $cita.id -and $atendida.estado -eq 'ATENDIDA' -and $atendida.pagoRegistrado) 'La cita debe figurar atendida y pagada.'
    $atendidas = @((Invoke-Prueba GET "$agendaEspecialidad&estado=ATENDIDA" 200 -Token $recepcion).Datos)
    Confirmar ($cita.id -in $atendidas.id) 'La agenda no refleja la atencion ya registrada.'
    $detalle = Invoke-Prueba GET $detalleConsulta 200 -Token $sesiones.MEDICO
    Confirmar ($detalle.NoStore -and $detalle.Datos.id -eq $consulta.id) 'El detalle clinico no coincide o permite almacenarse en cache.'
    Invoke-Prueba GET ($detalleConsulta + '0000') 404 -Token $sesiones.MEDICO | Out-Null
    Invoke-Prueba PATCH "/citas/$($cita.id)/inasistencia" 409 -Token $recepcion | Out-Null
    $receta = (Invoke-Prueba POST "$historia/consultas/$($consulta.id)/receta" 201 -Token $sesiones.MEDICO -Cuerpo @{
        medicamentos = @(@{ nombre = "Producto ficticio $sufijo"; dosis = 'Ejemplo'; frecuencia = 'Ejemplo'; duracion = 'Ejemplo' })
    }).Datos
    Write-Host "Receta de prueba: $($receta.codigo)"
    $altaCorreo = Esperar-Mensaje '/notificaciones/correos' $sesiones.ADMIN ('Confirmaci' + [char]0x00F3 + 'n de registro') $ficha.correo
    Confirmar ($altaCorreo.contenido -like "*PAC-$($paciente.id).") 'Falta el codigo de ficha en el correo de alta.'
    Invoke-Prueba POST $rutaReenvio 409 -Token $recepcion | Out-Null
    $rutaRecetas = "$historia/recetas"
    $listado = Invoke-Prueba GET $rutaRecetas 200 -Token $sesiones.MEDICO
    Confirmar ($listado.NoStore -and @($listado.Datos).Count -eq 1 -and $listado.Datos.id -eq $receta.id -and
        $listado.Datos.medicamentos[0].nombre -eq $receta.medicamentos[0].nombre) 'La receta no aparece en el listado del paciente.'
    Invoke-Prueba GET "/historias/paciente/$idAuxiliar/recetas" 404 -Token $sesiones.MEDICO | Out-Null
    $rutaRegistro = "/procesos/pacientes/$($paciente.id)"
    $procesoRegistro = Esperar-Proceso $rutaRegistro $sesiones.ADMIN '' 'CONFIRMACION_PUBLICADA'
    Confirmar ($procesoRegistro.codigoFicha -eq "PAC-$($paciente.id)" -and
        @($procesoRegistro.etapas | Where-Object { $_.iniciadaEn -and $_.finalizadaEn -and $null -ne $_.duracionMs }).Count -eq 2) 'El registro no cerro sus dos etapas.'
    Invoke-Prueba GET $rutaRegistro 403 -Token $recepcion | Out-Null
    $finAdmision = [TimeZoneInfo]::ConvertTimeFromUtc([datetime]::UtcNow, $lima).ToString('yyyy-MM-dd')
    $mediciones = (Invoke-Prueba GET "/reportes/admision?desde=$inicioAdmision&hasta=$finAdmision" 200 -Token $sesiones.ADMIN).Datos
    Confirmar ($mediciones.registro.muestras -ge 1 -and $null -ne $mediciones.registro.promedioMs -and
        $mediciones.agendamiento.muestras -ge 1 -and $null -ne $mediciones.agendamiento.promedioMs) 'Faltan las mediciones de admision.'
    Esperar-Mensaje '/notificaciones/correos' $sesiones.ADMIN "Receta digital $($receta.codigo)" $ficha.correo | Out-Null
    Esperar-Mensaje '/notificaciones/farmacia' $sesiones.FARMACIA "$($receta.codigo) emitida" 'Farmacia' | Out-Null
    Invoke-Prueba GET "$detalleConsulta/receta" 200 -Token $sesiones.MEDICO | Out-Null
    $examen = (Invoke-Prueba POST "$detalleConsulta/examenes" 201 -Token $sesiones.MEDICO -Cuerpo @{
        nombre = "Examen ficticio $sufijo"
    }).Datos
    $examenesPendientes = (Invoke-Prueba GET '/laboratorio/examenes' 200 -Token $sesiones.LABORATORIO).Datos
    Confirmar ($null -ne ($examenesPendientes | Where-Object id -eq $examen.id)) 'Falta el examen de prueba en Laboratorio.'
    Invoke-Prueba POST "/laboratorio/examenes/$($examen.id)/resultado" 200 -Token $sesiones.LABORATORIO -Cuerpo @{
        resultado = 'Resultado ficticio'
    } | Out-Null
    $examenClinico = (Invoke-Prueba GET "$detalleConsulta/examenes" 200 -Token $sesiones.MEDICO).Datos | Where-Object id -eq $examen.id
    Confirmar ($examenClinico.resultado -eq 'Resultado ficticio') 'No se encontro el resultado en la historia.'

    $rutaDerivaciones = "$detalleConsulta/derivaciones"
    Invoke-Prueba GET $rutaDerivaciones 403 -Token $recepcion | Out-Null
    $derivacion = (Invoke-Prueba POST $rutaDerivaciones 201 -Token $sesiones.MEDICO -Cuerpo @{
        especialidadId = $turno.especialidadId; motivo = 'Derivacion ficticia'
    }).Datos
    $derivaciones = (Invoke-Prueba GET $rutaDerivaciones 200 -Token $sesiones.MEDICO).Datos
    Confirmar ($null -ne ($derivaciones | Where-Object id -eq $derivacion.id)) 'No se encontro la derivacion en la historia.'

    $invitacion = Esperar-Mensaje '/notificaciones/correos' $sesiones.ADMIN ('Encuesta de atenci' + [char]0x00F3 + "n $($cita.codigoReserva)") $ficha.correo
    Confirmar (-not [string]::IsNullOrWhiteSpace($invitacion.tokenEncuesta)) 'El correo de la encuesta no tiene enlace.'
    $reporte = "/reportes/citas?desde=$($turno.fecha)&hasta=$($turno.fecha)"
    $previo = (Invoke-Prueba GET $reporte 200 -Token $sesiones.ADMIN).Datos.satisfaccion.respuestas
    $encuesta = @{ token = $invitacion.tokenEncuesta; calificacion = 4 }
    Invoke-Prueba POST '/encuestas/satisfaccion' 204 -Cuerpo $encuesta | Out-Null
    Invoke-Prueba POST '/encuestas/satisfaccion' 410 -Cuerpo $encuesta | Out-Null
    $posterior = (Invoke-Prueba GET $reporte 200 -Token $sesiones.ADMIN).Datos.satisfaccion.respuestas
    Confirmar ($posterior -eq ($previo + 1)) 'El reporte debe contar exactamente una respuesta adicional.'

    $rutaFarmacia = "/farmacia/recetas/$($receta.id)"
    $pendiente = (Invoke-Prueba GET $rutaFarmacia 200 -Token $sesiones.FARMACIA).Datos
    Confirmar ($pendiente.id -eq $receta.id -and -not $pendiente.entrega) 'La receta nueva debe estar pendiente.'
    $producto = (Invoke-Prueba POST '/farmacia/inventario' 201 -Token $sesiones.FARMACIA -Cuerpo @{
        nombre = $receta.medicamentos[0].nombre; stockInicial = 10
    }).Datos
    $unidades = @{ medicamentos = @(@{ posicion = 1; cantidad = 2 }) }
    $exceso = @{ medicamentos = @(@{ posicion = 1; cantidad = 11 }) }
    Invoke-Prueba POST "$rutaFarmacia/dispensacion" 409 -Token $sesiones.FARMACIA -Cuerpo $exceso | Out-Null
    $sinEntrega = (Invoke-Prueba GET $rutaFarmacia 200 -Token $sesiones.FARMACIA).Datos
    Confirmar (-not $sinEntrega.entrega -and $sinEntrega.medicamentos[0].stock -eq 10) 'El intento sin stock suficiente modifico la receta o el inventario.'
    $entrega = (Invoke-Prueba POST "$rutaFarmacia/dispensacion" 201 -Token $sesiones.FARMACIA -Cuerpo $unidades).Datos
    Invoke-Prueba POST "$rutaFarmacia/dispensacion" 409 -Token $sesiones.FARMACIA -Cuerpo $unidades | Out-Null
    $dispensada = (Invoke-Prueba GET $rutaFarmacia 200 -Token $sesiones.FARMACIA).Datos
    Confirmar ($dispensada.entrega.id -eq $entrega.id -and $entrega.recetaId -eq $receta.id -and
        $dispensada.medicamentos[0].productoId -eq $producto.id -and $dispensada.medicamentos[0].stock -eq 8 -and
        $dispensada.medicamentos[0].entregadas -eq 2) 'La entrega o el saldo de inventario no coincide.'
    Write-Host "Dispensacion de prueba: DIS-$($entrega.id)"

    Write-Host "`nSEGURIDAD: permisos del Gateway"
    $rutas = @(
        @{ Ruta = '/usuarios'; Permitidos = @('ADMIN') }
        @{ Ruta = '/notificaciones/correos'; Permitidos = @('ADMIN') }
        @{ Ruta = $busqueda; Permitidos = @('ADMIN', 'RECEPCION', 'MEDICO') }
        @{ Ruta = '/pacientes?page=0&size=1'; Permitidos = @('ADMIN', 'RECEPCION') }
        @{ Ruta = '/laboratorio/examenes'; Permitidos = @('LABORATORIO') }
        @{ Ruta = $agenda; Permitidos = @('RECEPCION', 'MEDICO') }
        @{ Ruta = $historia; Permitidos = @('MEDICO') }
        @{ Ruta = $rutaRecetas; Permitidos = @('MEDICO') }
        @{ Ruta = $detalleConsulta; Permitidos = @('MEDICO') }
        @{ Ruta = $rutaCaja; Permitidos = @('CAJA') }
        @{ Ruta = $rutaFarmacia; Permitidos = @('FARMACIA') }
        @{ Ruta = '/notificaciones/farmacia'; Permitidos = @('FARMACIA') }
    )
    foreach ($ruta in $rutas) {
        Invoke-Prueba GET $ruta.Ruta 401 -Silencio | Out-Null
        foreach ($rol in @('ADMIN', 'RECEPCION', 'MEDICO', 'CAJA', 'FARMACIA', 'LABORATORIO')) {
            $esperado = if ($rol -in $ruta.Permitidos) { 200 } else { 403 }
            try {
                Invoke-Prueba GET $ruta.Ruta $esperado -Token $sesiones[$rol] -Silencio | Out-Null
            } catch {
                throw "Rol $rol. $($_.Exception.Message)"
            }
        }
        Write-Host "$($ruta.Ruta) -> permisos verificados para 6 roles y sin sesion"
    }
    Invoke-Prueba POST '/citas' 403 -Token $sesiones.MEDICO -Cuerpo $reserva | Out-Null

    Write-Host "`nRENDIMIENTO: $Muestras solicitudes por operacion, secuenciales"
    $recepcionDemo = $cuentas[0]
    $resumen = @(
        Medir-Operacion 'Inicio de sesion' POST '/auth/login' -Cuerpo @{ usuario = $recepcionDemo.usuario; clave = $recepcionDemo.clave }
        Medir-Operacion 'Busqueda por DNI' GET $busqueda -Token $recepcion
        Medir-Operacion 'Citas del paciente' GET $agenda -Token $recepcion
        Medir-Operacion 'Historia clinica' GET $historia -Token $sesiones.MEDICO
        Medir-Operacion 'Receta en Farmacia' GET $rutaFarmacia -Token $sesiones.FARMACIA
    )
    $resumen | Format-Table Operacion, Muestras, MediaMs, P95Ms, MaxMs, Referencia -AutoSize
    if ($ReporteCsv) { $resumen | Export-Csv -LiteralPath $ReporteCsv -NoTypeInformation -Encoding UTF8 -NoClobber }
} finally {
    try {
        foreach ($cuenta in $cuentas) {
            try {
                $estado = (Invoke-Prueba PATCH "/usuarios/$($cuenta.id)/estado" 200 -Token $sesiones.ADMIN -Cuerpo @{ activo = $false }).Datos
                Confirmar ($estado.activo -eq $false) 'La cuenta sigue activa.'
                Invoke-Prueba POST '/auth/login' 401 -Cuerpo @{ usuario = $cuenta.usuario; clave = $cuenta.clave } -Silencio | Out-Null
            } catch {
                $limpiezaPendiente.Add($cuenta.usuario)
                Write-Warning "No se pudo verificar la desactivacion de $($cuenta.usuario)."
            }
        }
        if ($limpiezaPendiente.Count) { Write-Warning 'Revisa las cuentas indicadas antes de repetir la prueba.' }
    } finally {
        $cliente.Dispose()
    }
}
Confirmar ($limpiezaPendiente.Count -eq 0) 'La verificacion de cuentas temporales quedo incompleta.'
Write-Host "`nPruebas funcionales y de permisos aprobadas. Revisa la tabla de rendimiento."
