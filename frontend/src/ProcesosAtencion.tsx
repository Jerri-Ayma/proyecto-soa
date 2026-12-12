import { useEffect, useState, type FormEvent } from 'react'
import { ListTree, RefreshCw, Search } from 'lucide-react'
import { mensaje, type EtapaProceso, type PortalApi, type SeguimientoAtencion, type SeguimientoRegistro } from './api'
import { Encabezado } from './Encabezado'
import { fechaHora } from './time'
import { Aviso, Cargando } from './ui'

type Tipo = 'citas' | 'pacientes'
type Seguimiento = Pick<SeguimientoAtencion, 'instanciaId' | 'tareaActual' | 'etapas'> & {
  codigo: string; resultado: SeguimientoAtencion['resultado'] | SeguimientoRegistro['resultado']
}
const nombres = { recepcion: 'Recepción', caja: 'Caja', medico: 'Médico', registro: 'Registro', confirmacion: 'Confirmación' }
const resultados = {
  ATENDIDA: 'Atención completada', CANCELADA: 'Cita cancelada', NO_ASISTIO: 'No asistió',
  CONFIRMACION_PUBLICADA: 'Confirmación publicada', CONFIRMACION_RETIRADA: 'Confirmación retirada',
  SIN_CORREO_DE_PRUEBA: 'Ficha registrada sin correo de prueba',
}
const opciones = [
  { id: 'citas', titulo: 'Atención médica' },
  { id: 'pacientes', titulo: 'Registro de pacientes' },
] as const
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
  const [solicitud, setSolicitud] = useState<{ id: string; tipo: Tipo } | null>(null)
  const [proceso, setProceso] = useState<Seguimiento | null>(null)
  const [error, setError] = useState('')
  const [cargando, setCargando] = useState(false)

  useEffect(() => {
    if (!solicitud) return
    const controller = new AbortController()
    const busqueda = solicitud.tipo === 'citas'
      ? api.procesoAtencion(solicitud.id, controller.signal).then(datos => ({ ...datos, codigo: datos.codigoReserva }))
      : api.procesoRegistro(solicitud.id, controller.signal).then(datos => ({ ...datos, codigo: datos.codigoFicha }))
    busqueda
      .then(datos => { if (!controller.signal.aborted) setProceso(datos) })
      .catch(err => { if (!controller.signal.aborted) setError(mensaje(err)) })
      .finally(() => { if (!controller.signal.aborted) setCargando(false) })
    return () => controller.abort()
  }, [api, solicitud])

  function consultar(id: string) {
    setError('')
    setProceso(null)
    setCargando(true)
    setSolicitud({ id, tipo })
  }

  function buscar(e: FormEvent) {
    e.preventDefault()
    const prefijo = tipo === 'citas' ? 'CITA-' : 'PAC-'
    const match = new RegExp('^(?:' + prefijo + ')?([1-9][0-9]*)$', 'i').exec(codigo.trim())
    if (!match || !Number.isSafeInteger(Number(match[1]))) {
      setProceso(null)
      setError('Ingresa un código como ' + prefijo + '12.')
      return
    }
    setCodigo(prefijo + match[1])
    consultar(match[1])
  }

  return <>
    <Encabezado titulo="Procesos" descripcion="Consulta la etapa pendiente y el tiempo del registro o la atención." />
    <div className="filtros mb-5 w-fit flex-wrap" role="group" aria-label="Tipo de proceso">
      {opciones.map(opcion => <button type="button" key={opcion.id} aria-pressed={tipo === opcion.id} onClick={() => {
        if (tipo === opcion.id) return
        setTipo(opcion.id); setCodigo(''); setSolicitud(null); setProceso(null); setError(''); setCargando(false)
      }}>{opcion.titulo}</button>)}
    </div>
    <section className="tarjeta mb-5 max-w-[720px]" aria-labelledby="buscar-proceso">
      <div className="tarjeta-cabecera"><Search size={20} aria-hidden /><h2 id="buscar-proceso">Buscar proceso</h2></div>
      <form className="tarjeta-cuerpo busqueda-form" onSubmit={buscar}>
        <label className="campo flex-1"><span>{tipo === 'citas' ? 'Código de cita' : 'Código de ficha'}</span>
          <input required maxLength={24} placeholder={tipo === 'citas' ? 'Ej. CITA-12' : 'Ej. PAC-12'} value={codigo}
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
        <button type="button" className="boton boton-secundario ml-auto" onClick={() => consultar(solicitud.id)}>
          <RefreshCw size={16} aria-hidden />Actualizar
        </button>
      </div>
      <div className="tarjeta-cuerpo space-y-2">
        <p className="font-semibold">{proceso.resultado ? resultados[proceso.resultado] :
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
