export type Rol = 'ADMIN' | 'RECEPCION' | 'MEDICO' | 'FARMACIA' | 'CAJA' | 'LABORATORIO'
export const nombreRol: Record<Rol, string> = {
  ADMIN: 'Administración', RECEPCION: 'Recepción', MEDICO: 'Médico', FARMACIA: 'Farmacia', CAJA: 'Caja',
  LABORATORIO: 'Laboratorio',
}
export type Sesion = { accessToken: string; refreshToken: string; expiresIn: number; rol: Rol }
export type Paciente = {
  id: number; dni: string; nombres: string; apellidos: string
  telefono: string | null; correo: string | null; direccion: string | null; activo: boolean
}
export type PaginaPacientes = { pagina: number; size: number; total: number; haySiguiente: boolean; resultados: Paciente[] }
export type DatosPaciente = Omit<Paciente, 'id' | 'activo'>
export type BajaPaciente = { accion: 'ELIMINADO'; paciente: null } | { accion: 'DESACTIVADO'; paciente: Paciente }
export type Especialidad = { id: number; nombre: string }
export const nombreModalidad = { PRESENCIAL: 'Presencial', TELECONSULTA: 'Teleconsulta' } as const
export type Modalidad = keyof typeof nombreModalidad
export type Turno = { especialidadId: number; fecha: string; hora: string; modalidad?: Modalidad }
export type Cita = {
  id: number; pacienteId: number; especialidadId: number; inicio: string
  codigoReserva: string; estado: 'PROGRAMADA' | 'CANCELADA' | 'ATENDIDA' | 'NO_ASISTIO'; pagoRegistrado: boolean
  modalidad: Modalidad
  satisfaccionRegistrada: boolean
}
export type CitaAgenda = Pick<Cita, 'id' | 'especialidadId' | 'inicio' | 'estado' | 'codigoReserva'> & {
  paciente: string; especialidad: string
}
export type FiltrosAgenda = { fecha: string; especialidadId?: string; estado?: Cita['estado'] }
export type IndicadoresCitas = {
  tasaCancelacion: number | null; tasaInasistencia: number | null; diasHastaAtencion: number | null
  citasConTiempo: number
}
export type ResumenCitas = {
  programadas: number; atendidas: number; canceladas: number; inasistencias: number; indicadores: IndicadoresCitas
  satisfaccion: SatisfaccionCitas
}
export type SatisfaccionCitas = { promedio: number | null; respuestas: number }
export type FilaReporteCitas = Omit<ResumenCitas, 'satisfaccion'> & {
  especialidadId: number; especialidad: string; modalidad: Modalidad
}
export type ReporteCitas = { resumen: ResumenCitas; desglose: FilaReporteCitas[] }
export type EtapaProceso = {
  clave: 'recepcion' | 'caja' | 'medico' | 'registro' | 'confirmacion' | 'emision' | 'liquidacion'
  iniciadaEn: string | null; finalizadaEn: string | null; duracionMs: number | null
}
export type SeguimientoAtencion = {
  instanciaId: string; codigoReserva: string; tareaActual: EtapaProceso['clave'] | null
  resultado: 'ATENDIDA' | 'CANCELADA' | 'NO_ASISTIO' | null
  etapas: EtapaProceso[]
}
export type SeguimientoRegistro = Omit<SeguimientoAtencion, 'codigoReserva' | 'resultado'> & {
  codigoFicha: string
  resultado: 'CONFIRMACION_PUBLICADA' | 'CONFIRMACION_RETIRADA' | 'SIN_CORREO_DE_PRUEBA' | null
}
export type SeguimientoFacturacion = Omit<SeguimientoAtencion, 'codigoReserva' | 'resultado'> & {
  codigoComprobante: string
  resultado: 'VIGENTE' | 'ANULADO' | null
}
export type MedicionAdmision = { muestras: number; promedioMs: number | null }
export type IndicadoresAdmision = { registro: MedicionAdmision; agendamiento: MedicionAdmision }
export type TraficoGateway = {
  solicitudes: number; erroresCliente: number; erroresServidor: number; mediaMs: number | null; maxMs: number | null
}
export type MonitoreoGateway = {
  fecha: string
  ventanaSegundos: number
  trafico: TraficoGateway
  servicios: {
    nombre: string
    sonda: {
      estado: 'DISPONIBLE' | 'DEGRADADO' | 'SIN_RESPUESTA' | 'PENDIENTE'
      codigoHttp: number | null; latenciaMs: number | null; comprobadaEn: string | null
    }
    trafico: TraficoGateway
  }[]
  alerta: { activa: boolean; rechazos: number; umbral: number; ventanaSegundos: number }
  rechazos: { fecha: string; servicio: string; codigoHttp: number }[]
}
export type Usuario = { id: number; usuario: string; rol: Rol; activo: boolean }
export type DatosConsulta = { motivo: string; sintomas: string | null; diagnostico: string; observaciones: string | null }
export type Consulta = DatosConsulta & {
  id: number; pacienteId: number; citaId: number; medico: string; registradaEn: string; modalidad: Modalidad
}
export type FiltrosConsulta = { dni?: string; nombre?: string; fecha?: string }
export type ResultadoConsulta = Pick<Paciente, 'dni' | 'nombres' | 'apellidos'> & {
  consultaId: number; pacienteId: number; citaId: number; registradaEn: string
}
export type BusquedaConsultas = { pagina: number; haySiguiente: boolean; resultados: ResultadoConsulta[] }
export type Derivacion = {
  id: number; especialidadId: number; especialidad: string; motivo: string; medico: string; registradaEn: string
}
export type Examen = {
  id: number; nombre: string; solicitadoPor: string; solicitadoEn: string
  resultado: string | null; registradoPor: string | null; registradoEn: string | null
}
export type ExamenPendiente = Pick<Examen, 'id' | 'nombre' | 'solicitadoEn'> & { paciente: string; dni: string }
export type Medicamento = { nombre: string; dosis: string; frecuencia: string; duracion: string }
export type Receta = {
  id: number; codigo: string; consultaId: number; medico: string; emitidaEn: string; medicamentos: Medicamento[]
}
export type Producto = { id: number; nombre: string; stock: number }
export type Entrega = { id: number; recetaId: number; usuario: string; entregadaEn: string }
export type RecetaFarmacia = {
  id: number; paciente: string; dni: string; medico: string; emitidaEn: string; entrega: Entrega | null
  medicamentos: (Medicamento & { posicion: number; productoId: number | null; stock: number | null; entregadas: number | null })[]
}
export type CitaCaja = {
  id: number; paciente: string; dni: string; especialidadId: number; especialidad: string
  inicio: string; estado: Cita['estado']; tarifa: number | null; compensacionPendiente: boolean
}
export type MetodoPago = 'EFECTIVO' | 'TARJETA' | 'TRANSFERENCIA'
export type TipoComprobante = 'BOLETA' | 'FACTURA'
export type Comprobante = {
  id: number; codigo: string; citaId: number; paciente: string; dni: string; especialidad: string
  inicioCita: string; importe: number; moneda: 'PEN'; metodo: MetodoPago; tipo: TipoComprobante
  usuario: string; registradoEn: string
  estado: 'VIGENTE' | 'ANULADO'; anulable: boolean
  anuladoEn: string | null; anuladoPor: string | null; motivoAnulacion: string | null
}

export type MensajeBandeja = {
  id: number
  referenciaId: number
  destinatario: string
  asunto: string
  contenido: string
  publicadoEn: string
  tokenEncuesta: string | null
}

export class ApiError extends Error {
  constructor(public readonly status: number, message: string) { super(message) }
}

async function request<T>(path: string, options: {
  token?: string; method?: string; body?: unknown; signal?: AbortSignal; pdf?: boolean
} = {}): Promise<T> {
  const headers = new Headers({ Accept: options.pdf ? 'application/pdf, application/problem+json' : 'application/json, application/problem+json' })
  if (options.token) headers.set('Authorization', 'Bearer ' + options.token)
  if (options.body !== undefined) headers.set('Content-Type', 'application/json')
  let response: Response
  try {
    response = await fetch('/api/v1' + path, {
      method: options.method ?? 'GET',
      signal: options.signal,
      headers,
      body: options.body === undefined ? undefined : JSON.stringify(options.body),
    })
  } catch (error) {
    if (options.signal?.aborted) throw error
    throw new ApiError(0, 'No se pudo conectar con el portal. Comprueba que el Gateway esté en ejecución.')
  }
  if (!response.ok) {
    const detail = await response.json().catch(() => null) as { detail?: string } | null
    const message = response.status >= 500
      ? detail?.detail && response.status === 503 ? detail.detail : 'El servicio no está disponible. Vuelve a intentarlo.'
      : detail?.detail || ({
        400: 'Revisa los datos ingresados.',
        401: 'La sesión no es válida o ha vencido.',
        403: 'Tu rol no tiene permiso para realizar esta operación.',
        404: 'No se encontró el registro.',
        409: 'El registro ya existe o el horario está ocupado.',
      } as Record<number, string>)[response.status] || 'No se pudo completar la solicitud.'
    throw new ApiError(response.status, message)
  }
  return (response.status === 204 ? undefined : options.pdf ? await response.blob() : await response.json()) as T
}

export function login(usuario: string, clave: string) {
  return request<Sesion>('/auth/login', { method: 'POST', body: { usuario, clave } })
}

export function renovarSesion(refreshToken: string) {
  return request<Sesion>('/auth/refresh', { method: 'POST', body: { refreshToken } })
}

export function cerrarSesion(token: string) {
  return request<void>('/auth/logout', { method: 'POST', token })
}

export function responderEncuesta(token: string, calificacion: number) {
  return request<void>('/encuestas/satisfaccion', { method: 'POST', body: { token, calificacion } })
}

export function api(token: string, onUnauthorized: () => void) {
  const run = async <T>(path: string, options: Omit<NonNullable<Parameters<typeof request>[1]>, 'token'> = {}) => {
    try { return await request<T>(path, { ...options, token }) }
    catch (error) {
      if (error instanceof ApiError && error.status === 401) onUnauthorized()
      throw error
    }
  }
  return {
    monitoreo: (signal?: AbortSignal) => run<MonitoreoGateway>('/monitoreo', { signal }),
    buscarPaciente: (dni: string, signal?: AbortSignal) =>
      run<Paciente>('/pacientes/buscar?dni=' + encodeURIComponent(dni), { signal }),
    crearPaciente: (body: DatosPaciente) => run<Paciente>('/pacientes', { method: 'POST', body }),
    editarPaciente: (id: number, body: DatosPaciente) => run<Paciente>('/pacientes/' + id, { method: 'PUT', body }),
    listarPacientes: (pagina: number, signal?: AbortSignal) =>
      run<PaginaPacientes>('/pacientes?page=' + pagina + '&size=20', { signal }),
    darDeBajaPaciente: (id: number, eliminar = false) => eliminar
      ? run<BajaPaciente>('/pacientes/' + id, { method: 'DELETE' })
      : run<BajaPaciente>('/pacientes/' + id + '/baja', { method: 'PATCH' }),
    especialidades: (signal?: AbortSignal) => run<Especialidad[]>('/especialidades', { signal }),
    agendaGeneral: (filtros: FiltrosAgenda, signal?: AbortSignal) =>
      run<CitaAgenda[]>('/citas?' + new URLSearchParams(filtros), { signal }),
    citasPaciente: (id: number, signal?: AbortSignal) => run<Cita[]>('/citas/paciente/' + id, { signal }),
    reporteCitas: (rango: { desde: string; hasta: string }, signal?: AbortSignal) =>
      run<ReporteCitas>('/reportes/citas/desglose?' + new URLSearchParams(rango), { signal }),
    indicadoresAdmision: (rango: { desde: string; hasta: string }, signal?: AbortSignal) =>
      run<IndicadoresAdmision>('/reportes/admision?' + new URLSearchParams(rango), { signal }),
    procesoAtencion: (citaId: string, signal?: AbortSignal) =>
      run<SeguimientoAtencion>('/procesos/citas/' + encodeURIComponent(citaId), { signal }),
    procesoRegistro: (pacienteId: string, signal?: AbortSignal) =>
      run<SeguimientoRegistro>('/procesos/pacientes/' + encodeURIComponent(pacienteId), { signal }),
    procesoFacturacion: (id: string, signal?: AbortSignal) =>
      run<SeguimientoFacturacion>('/procesos/comprobantes/' + encodeURIComponent(id), { signal }),
    disponibilidad: (especialidadId: number, fecha: string, signal?: AbortSignal) =>
      run<string[]>('/citas/disponibilidad?' + new URLSearchParams({ especialidadId: String(especialidadId), fecha }), { signal }),
    reservar: (pacienteId: number, turno: Turno) =>
      run<Cita>('/citas', { method: 'POST', body: { pacienteId, turno } }),
    reprogramar: (id: number, turno: Turno) => run<Cita>('/citas/' + id, { method: 'PUT', body: turno }),
    cancelar: (id: number) => run<void>('/citas/' + id, { method: 'DELETE' }),
    reenviarConfirmacion: (id: number) => run<{ estado: 'ENCOLADA' }>(`/citas/${id}/confirmacion/reenviar`, { method: 'POST' }),
    registrarInasistencia: (id: number) => run<void>(`/citas/${id}/inasistencia`, { method: 'PATCH' }),
    usuarios: (signal?: AbortSignal) => run<Usuario[]>('/usuarios', { signal }),
    crearCuenta: (usuario: string, clave: string, rol: Exclude<Rol, 'ADMIN'>) =>
      run<Usuario>('/usuarios', { method: 'POST', body: { usuario, clave, rol } }),
    buscarConsultas: (filtros: FiltrosConsulta, pagina: number, signal?: AbortSignal) =>
      run<BusquedaConsultas>('/historias/consultas/buscar?' + new URLSearchParams({
        ...filtros, pagina: String(pagina),
      }), { signal }),
    historia: (pacienteId: number, signal?: AbortSignal) =>
      run<{ pacienteId: number; consultas: Consulta[] }>('/historias/paciente/' + pacienteId, { signal }),
    registrarConsulta: (cita: Cita, datos: DatosConsulta) =>
      run<Consulta>('/historias/paciente/' + cita.pacienteId + '/consultas', {
        method: 'POST',
        body: { ...datos, citaId: cita.id, especialidadId: cita.especialidadId, inicioCita: cita.inicio },
      }),
    receta: (pacienteId: number, consultaId: number, signal?: AbortSignal) =>
      run<{ receta: Receta | null }>(`/historias/paciente/${pacienteId}/consultas/${consultaId}/receta`, { signal }),
    emitirReceta: (pacienteId: number, consultaId: number, medicamentos: Medicamento[]) =>
      run<Receta>(`/historias/paciente/${pacienteId}/consultas/${consultaId}/receta`, {
        method: 'POST', body: { medicamentos },
      }),
    derivacionesConsulta: (pacienteId: number, consultaId: number, signal?: AbortSignal) =>
      run<Derivacion[]>(`/historias/paciente/${pacienteId}/consultas/${consultaId}/derivaciones`, { signal }),
    crearDerivacion: (pacienteId: number, consultaId: number, especialidadId: number, motivo: string) =>
      run<Derivacion>(`/historias/paciente/${pacienteId}/consultas/${consultaId}/derivaciones`, {
        method: 'POST', body: { especialidadId, motivo },
      }),
    examenesConsulta: (pacienteId: number, consultaId: number, signal?: AbortSignal) =>
      run<Examen[]>(`/historias/paciente/${pacienteId}/consultas/${consultaId}/examenes`, { signal }),
    solicitarExamen: (pacienteId: number, consultaId: number, nombre: string) =>
      run<Examen>(`/historias/paciente/${pacienteId}/consultas/${consultaId}/examenes`, {
        method: 'POST', body: { nombre },
      }),
    examenesPendientes: (signal?: AbortSignal) => run<ExamenPendiente[]>('/laboratorio/examenes', { signal }),
    registrarResultado: (id: number, resultado: string) =>
      run<Examen>(`/laboratorio/examenes/${id}/resultado`, { method: 'POST', body: { resultado } }),
    recetaFarmacia: (id: string, signal?: AbortSignal) =>
      run<RecetaFarmacia>('/farmacia/recetas/' + id, { signal }),
    inventario: (signal?: AbortSignal) => run<Producto[]>('/farmacia/inventario', { signal }),
    crearProducto: (nombre: string, stockInicial: number) =>
      run<Producto>('/farmacia/inventario', { method: 'POST', body: { nombre, stockInicial } }),
    ingresarStock: (id: number, cantidad: number) =>
      run<Producto>(`/farmacia/inventario/${id}/entradas`, { method: 'POST', body: { cantidad } }),
    dispensar: (id: number, medicamentos: { posicion: number; cantidad: number }[]) =>
      run<Entrega>(`/farmacia/recetas/${id}/dispensacion`, { method: 'POST', body: { medicamentos } }),
    dispensaciones: (signal?: AbortSignal) => run<Entrega[]>('/farmacia/dispensaciones', { signal }),
    citaCaja: (id: string, signal?: AbortSignal) =>
      run<{ cita: CitaCaja; comprobante: Comprobante | null }>('/caja/citas/' + id, { signal }),
    cobrarCita: (cita: CitaCaja, metodo: MetodoPago, tipo: TipoComprobante) =>
      run<Comprobante>(`/caja/citas/${cita.id}/pagos`, {
        method: 'POST', body: {
          metodo, tipo, especialidadId: cita.especialidadId, inicioCita: cita.inicio, importeEsperado: cita.tarifa,
        },
      }),
    comprobanteCaja: (id: number, signal?: AbortSignal) => run<Comprobante>('/caja/comprobantes/' + id, { signal }),
    descargarComprobante: (id: number) => run<Blob>('/caja/comprobantes/' + id + '/pdf', { pdf: true }),
    anularComprobante: (id: number, motivo: string) =>
      run<Comprobante>(`/caja/comprobantes/${id}/anulacion`, { method: 'PATCH', body: { motivo } }),
    comprobantesCaja: (signal?: AbortSignal) => run<Comprobante[]>('/caja/comprobantes', { signal }),
    notificaciones: (bandeja: 'correos' | 'farmacia', signal?: AbortSignal) =>
      run<MensajeBandeja[]>('/notificaciones/' + bandeja, { signal }),
  }
}

export type PortalApi = ReturnType<typeof api>
export function mensaje(error: unknown) {
  return error instanceof ApiError ? error.message : 'Ocurrió un error al procesar la solicitud.'
}
