import { useEffect, useState, type FormEvent } from 'react'
import { ListTree, RefreshCw, Search } from 'lucide-react'
import { ApiError, mensaje, type EtapaProceso, type PortalApi, type SeguimientoAtencion, type SeguimientoFacturacion, type SeguimientoRegistro } from './api'
import { Encabezado } from './Encabezado'
import { fechaHora } from './time'
import { Aviso, Cargando } from './ui'

type Tipo = 'citas' | 'pacientes' | 'comprobantes'
type Seguimiento = Pick<SeguimientoAtencion, 'instanciaId' | 'tareaActual' | 'etapas'> & {
  codigo: string; resultado: SeguimientoAtencion['resultado'] | SeguimientoRegistro['resultado'] | SeguimientoFacturacion['resultado']
}
const nombres = {
  recepcion: 'Recepción', caja: 'Caja', medico: 'Médico', registro: 'Registro', confirmacion: 'Confirmación',
  emision: 'Emisión', liquidacion: 'Cierre',
}
const resultados = {
  ATENDIDA: 'Atención completada', CANCELADA: 'Cita cancelada', NO_ASISTIO: 'No asistió',
  CONFIRMACION_PUBLICADA: 'Confirmación publicada', CONFIRMACION_RETIRADA: 'Confirmación retirada',
  SIN_CORREO_DE_PRUEBA: 'Ficha registrada sin correo de prueba',
  VIGENTE: 'Comprobante vigente', ANULADO: 'Comprobante anulado',
}
const opciones = [
  { id: 'citas', titulo: 'Atención médica' },
  { id: 'pacientes', titulo: 'Registro de pacientes' },
  { id: 'comprobantes', titulo: 'Facturación' },
] as const
const busquedas = {
  citas: { etiqueta: 'Código de cita', ejemplo: 'CITA-12', patron: /^(CITA-)?([1-9][0-9]*)$/i },
  pacientes: { etiqueta: 'Código de ficha', ejemplo: 'PAC-12', patron: /^(PAC-)?([1-9][0-9]*)$/i },
  comprobantes: { etiqueta: 'Código de comprobante', ejemplo: 'BOL-12', patron: /^(BOL-|FAC-)?([1-9][0-9]*)$/i },
}
const decimal = new Intl.NumberFormat('es-PE', { maximumFractionDigits: 1 })

function duracion(ms: number | null) {
  if (ms === null) return '—'
  if (ms < 1000) return decimal.format(ms) + ' ms'
  const segundos = Math.floor(ms / 1000)
  if (segundos < 60) return segundos + ' s'
  const minutos = Math.floor(segundos / 60)
  if (minutos < 60) return minutos + ' min ' + (segundos % 60) + ' s'
  const horas = Math.floor(minutos / 60)
  if (horas < 24) return horas + ' h ' + (minutos % 60) + ' min'
  return Math.floor(horas / 24) + ' d ' + (horas % 24) + ' h'
}

function estadoEtapa(etapa: EtapaProceso, proceso: Seguimiento) {
  if (proceso.tareaActual === etapa.clave) return 'Pendiente'
  if (etapa.clave === 'confirmacion') {
    if (proceso.resultado === 'SIN_CORREO_DE_PRUEBA') return 'No requerida'
    if (proceso.resultado === 'CONFIRMACION_RETIRADA') return 'Interrumpida'
  }
  if (!etapa.finalizadaEn) return 'Sin iniciar'
  const pasoPorMedico = proceso.etapas.some(e => e.clave === 'medico' && e.iniciadaEn !== null)
  if ((proceso.resultado === 'CANCELADA' || proceso.resultado === 'NO_ASISTIO') &&
      (etapa.clave === 'medico' || (etapa.clave === 'caja' && !pasoPorMedico))) {
    return 'Interrumpida'
  }
  return 'Completada'
}

export default function ProcesosAtencion({ api }: { api: PortalApi }) {
  const [tipo, setTipo] = useState<Tipo>('citas')
  const [codigo, setCodigo] = useState('')
  const [solicitud, setSolicitud] = useState<{ id: string; tipo: Tipo; codigo: string } | null>(null)
  const [proceso, setProceso] = useState<Seguimiento | null>(null)
  const [error, setError] = useState('')
  const [cargando, setCargando] = useState(false)

  useEffect(() => {
    if (!solicitud) return
    const controller = new AbortController()
    const { id, tipo, codigo } = solicitud
    const busqueda = tipo === 'citas'
      ? api.procesoAtencion(id, controller.signal).then(datos => ({ ...datos, codigo: datos.codigoReserva }))
      : tipo === 'pacientes'
        ? api.procesoRegistro(id, controller.signal).then(datos => ({ ...datos, codigo: datos.codigoFicha }))
        : api.procesoFacturacion(id, controller.signal).then(datos => ({ ...datos, codigo: datos.codigoComprobante }))
    busqueda
      .then(datos => {
        if (controller.signal.aborted) return
        if (codigo !== id && codigo !== datos.codigo) throw new ApiError(404, 'El comprobante no corresponde a ese código.')
        setProceso(datos)
      })
      .catch(err => { if (!controller.signal.aborted) setError(mensaje(err)) })
      .finally(() => { if (!controller.signal.aborted) setCargando(false) })
    return () => controller.abort()
  }, [api, solicitud])

  function consultar(id: string, codigo: string) {
    setError('')
    setProceso(null)
    setCargando(true)
    setSolicitud({ id, tipo, codigo })
  }

  function buscar(e: FormEvent) {
    e.preventDefault()
    const match = busquedas[tipo].patron.exec(codigo.trim())
    if (!match || !Number.isSafeInteger(Number(match[2]))) {
      setProceso(null)
      setError('Ingresa un código como ' + busquedas[tipo].ejemplo + '.')
      return
    }
    const normalizado = (match[1] ?? '').toUpperCase() + match[2]
    setCodigo(normalizado)
    consultar(match[2], normalizado)
  }

  return <>
    <Encabezado titulo="Procesos" descripcion="Consulta la etapa pendiente, el resultado y los tiempos de cada proceso." />
    <div className="filtros mb-5 w-fit flex-wrap" role="group" aria-label="Tipo de proceso">
      {opciones.map(opcion => <button type="button" key={opcion.id} aria-pressed={tipo === opcion.id} onClick={() => {
        if (tipo === opcion.id) return
        setTipo(opcion.id); setCodigo(''); setSolicitud(null); setProceso(null); setError(''); setCargando(false)
      }}>{opcion.titulo}</button>)}
    </div>
    <section className="tarjeta mb-5 max-w-[720px]" aria-labelledby="buscar-proceso">
      <div className="tarjeta-cabecera"><Search size={20} aria-hidden /><h2 id="buscar-proceso">Buscar proceso</h2></div>
      <form className="tarjeta-cuerpo busqueda-form" onSubmit={buscar}>
        <label className="campo flex-1"><span>{busquedas[tipo].etiqueta}</span>
          <input required maxLength={24} placeholder={'Ej. ' + busquedas[tipo].ejemplo} value={codigo}
            onChange={e => { setCodigo(e.target.value); setError('') }} />
        </label>
        <button className="boton boton-primario" disabled={cargando}><Search size={17} aria-hidden />Consultar</button>
      </form>
      {error && <div className="tarjeta-mensaje"><Aviso>{error}</Aviso></div>}
    </section>
    {cargando && <Cargando texto="Consultando el proceso…" />}
    {proceso && solicitud && <section className="tarjeta" aria-labelledby="detalle-proceso">
      <div className="tarjeta-cabecera flex-wrap py-3">
        <ListTree size={20} aria-hidden />
        <h2 id="detalle-proceso">{proceso.codigo}</h2>
        <button type="button" className="boton boton-secundario ml-auto" onClick={() => consultar(solicitud.id, solicitud.codigo)}>
          <RefreshCw size={16} aria-hidden />Actualizar
        </button>
      </div>
      <div className="tarjeta-cuerpo space-y-2">
        <p className="font-semibold">{proceso.resultado ? resultados[proceso.resultado] :
          proceso.tareaActual === 'liquidacion' ? 'Comprobante emitido' :
            proceso.tareaActual ? 'Pendiente en ' + nombres[proceso.tareaActual] : 'En proceso'}</p>
        <p className="break-all text-sm text-muted">Instancia BPM {proceso.instanciaId}</p>
      </div>
      <div className="tabla-scroll">
        <table className="tabla">
          <thead><tr>
            <th scope="col">Etapa</th><th scope="col">Estado</th><th scope="col">Inicio</th>
            <th scope="col">Fin</th><th scope="col">Tiempo transcurrido</th>
          </tr></thead>
          <tbody>{proceso.etapas.map(etapa => <tr key={etapa.clave}>
            <th scope="row">{nombres[etapa.clave]}</th>
            <td>{estadoEtapa(etapa, proceso)}</td>
            <td>{etapa.iniciadaEn ? fechaHora(etapa.iniciadaEn) : '—'}</td>
            <td>{etapa.finalizadaEn ? fechaHora(etapa.finalizadaEn) : '—'}</td>
            <td className="tabular-nums">{duracion(etapa.duracionMs)}</td>
          </tr>)}</tbody>
        </table>
      </div>
    </section>}
  </>
}
