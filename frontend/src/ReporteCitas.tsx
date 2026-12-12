import { useEffect, useState, type FormEvent } from 'react'
import { CalendarCheck, CalendarDays, CalendarX, ChartColumn, Search, UserRoundX } from 'lucide-react'
import { mensaje, nombreModalidad, type FilaReporteCitas, type IndicadoresAdmision, type PortalApi, type ReporteCitas as DatosReporte, type ResumenCitas } from './api'
import { Encabezado } from './Encabezado'
import { fechaCita, hoyEnLima } from './time'
import { Aviso, Cargando } from './ui'

type Rango = { desde: string; hasta: string }
type Resultado = (DatosReporte & { admision: IndicadoresAdmision }) | { error: string }

const estados = [
  { id: 'programadas', etiqueta: 'Programadas', icono: CalendarDays },
  { id: 'atendidas', etiqueta: 'Atendidas', icono: CalendarCheck },
  { id: 'canceladas', etiqueta: 'Canceladas', icono: CalendarX },
  { id: 'inasistencias', etiqueta: 'Inasistencias', icono: UserRoundX },
] as const
const numero = new Intl.NumberFormat('es-PE')
const decimal = new Intl.NumberFormat('es-PE', { maximumFractionDigits: 2 })
const porcentaje = new Intl.NumberFormat('es-PE', { style: 'percent', maximumFractionDigits: 2 })

const tasas = [
  { id: 'tasaCancelacion', etiqueta: 'Tasa de cancelación', base: 'Sobre todas las citas del período' },
  { id: 'tasaInasistencia', etiqueta: 'Tasa de inasistencia', base: 'Sobre citas atendidas o con inasistencia registrada' },
] as const

function formatearTasa(tasa: number | null) {
  return tasa === null ? 'Sin datos' : porcentaje.format(tasa / 100)
}

function formatearDias(dias: number | null) {
  return dias === null ? 'Sin datos' : decimal.format(dias) + ' d'
}

function muestra(total: number) {
  return numero.format(total) + (total === 1 ? ' cita con fechas registradas' : ' citas con fechas registradas')
}

function mesActual(): Rango {
  const hoy = hoyEnLima()
  const [ano, mes] = hoy.split('-').map(Number)
  const desde = hoy.slice(0, 7) + '-01'
  const hasta = new Date(Date.UTC(ano, mes, 0)).toISOString().slice(0, 10)
  return { desde, hasta }
}

export default function ReporteCitas({ api }: { api: PortalApi }) {
  const [rango, consultar] = useState(mesActual)
  const [filtro, editar] = useState(rango)
  const [resultado, setResultado] = useState<Resultado | null>(null)
  const [errorFiltro, setErrorFiltro] = useState('')

  useEffect(() => {
    const controller = new AbortController()
    Promise.all([api.reporteCitas(rango, controller.signal), api.indicadoresAdmision(rango, controller.signal)])
      .then(([reporte, admision]) => { if (!controller.signal.aborted) setResultado({ ...reporte, admision }) })
      .catch(error => { if (!controller.signal.aborted) setResultado({ error: mensaje(error) }) })
    return () => controller.abort()
  }, [api, rango])

  function aplicar(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    if (filtro.desde > filtro.hasta) {
      setErrorFiltro('La fecha final debe ser igual o posterior a la inicial.')
      return
    }
    setErrorFiltro('')
    setResultado(null)
    consultar({ ...filtro })
  }

  return <>
    <Encabezado titulo="Reportes de citas" descripcion="Consulta los estados e indicadores por fecha del turno, especialidad y modalidad." />
    <section className="tarjeta mb-5" aria-labelledby="filtro-reporte">
      <div className="tarjeta-cabecera"><CalendarDays size={20} aria-hidden /><h2 id="filtro-reporte">Rango de fechas</h2></div>
      <form className="tarjeta-cuerpo grid gap-4 sm:grid-cols-[minmax(0,1fr)_minmax(0,1fr)_auto] sm:items-end" onSubmit={aplicar}>
        <label className="campo min-w-0"><span>Desde</span>
          <input type="date" required min="0001-01-01" max="9999-12-31" value={filtro.desde}
            onChange={e => { editar({ ...filtro, desde: e.target.value }); setErrorFiltro('') }} />
        </label>
        <label className="campo min-w-0"><span>Hasta</span>
          <input type="date" required min="0001-01-01" max="9999-12-31" value={filtro.hasta}
            onChange={e => { editar({ ...filtro, hasta: e.target.value }); setErrorFiltro('') }} />
        </label>
        <button className="boton boton-primario" disabled={!resultado}><Search size={17} aria-hidden />Consultar</button>
      </form>
      {errorFiltro && <div className="tarjeta-mensaje"><Aviso>{errorFiltro}</Aviso></div>}
    </section>
    {resultado === null ? <Cargando texto="Consultando citas…" /> :
      'error' in resultado ? <Aviso>{resultado.error}</Aviso> :
        <section className="reporte-resultados" aria-labelledby="resumen-reporte" aria-live="polite">
          <h2 id="resumen-reporte" className="reporte-periodo">
            Del {fechaCita(rango.desde + 'T00:00:00')} al {fechaCita(rango.hasta + 'T00:00:00')}
          </h2>
          <dl className="reporte-indicadores grid-cols-1 sm:grid-cols-2 xl:grid-cols-4">
            {estados.map(({ id, etiqueta, icono: Icono }) =>
              <div key={id} className="tarjeta reporte-indicador" data-estado={id}>
                <span className="reporte-icono"><Icono size={21} aria-hidden /></span>
                <div>
                  <dt>{etiqueta}</dt>
                  <dd>{numero.format(resultado.resumen[id])}</dd>
                </div>
              </div>
            )}
          </dl>
          <Indicadores resumen={resultado.resumen} />
          <TiemposAdmision datos={resultado.admision} />
          <DesgloseCitas filas={resultado.desglose} />
        </section>}
  </>
}

function TiemposAdmision({ datos }: { datos: IndicadoresAdmision }) {
  const mediciones = [
    { nombre: 'Tiempo promedio de registro', medicion: datos.registro },
    { nombre: 'Tiempo promedio de agendamiento', medicion: datos.agendamiento },
  ]
  return <section className="tarjeta" aria-labelledby="tiempos-admision">
    <div className="tarjeta-cabecera">
      <ChartColumn size={20} aria-hidden /><h3 id="tiempos-admision">Tiempos de admisión</h3>
    </div>
    <div className="tarjeta-cuerpo space-y-4">
      <p className="text-sm text-muted">El filtro toma la fecha en que se guardó el registro o la reserva, en hora de Lima.</p>
      <dl className="grid gap-4 sm:grid-cols-2">
        {mediciones.map(({ nombre, medicion }) => <div key={nombre} className="rounded-xl border border-linea bg-papel p-4">
          <dt className="text-sm font-semibold">{nombre}</dt>
          <dd className="mt-2 text-xl font-bold tabular-nums">
            {medicion.promedioMs === null ? 'Sin datos' : medicion.promedioMs < 1000
              ? numero.format(medicion.promedioMs) + ' ms' : decimal.format(medicion.promedioMs / 1000) + ' s'}
          </dd>
          <dd className="mt-1 text-xs text-muted">
            {numero.format(medicion.muestras)} {medicion.muestras === 1 ? 'medición' : 'mediciones'}
          </dd>
        </div>)}
      </dl>
    </div>
  </section>
}

function Indicadores({ resumen }: { resumen: ResumenCitas }) {
  const { indicadores: datos, satisfaccion } = resumen
  return <section className="tarjeta" aria-labelledby="indicadores-citas">
    <div className="tarjeta-cabecera">
      <ChartColumn size={20} aria-hidden /><h3 id="indicadores-citas">Indicadores operativos</h3>
    </div>
    <dl className="tarjeta-cuerpo grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
      {tasas.map(({ id, etiqueta, base }) => <div key={id} className="rounded-xl border border-linea bg-papel p-4">
        <dt className="text-sm font-semibold">{etiqueta}</dt>
        <dd className="mt-2 text-xl font-bold tabular-nums">{formatearTasa(datos[id])}</dd>
        <dd className="mt-1 text-xs text-muted">{base}</dd>
      </div>)}
      <div className="rounded-xl border border-linea bg-papel p-4">
        <dt className="text-sm font-semibold">Tiempo promedio hasta la atención</dt>
        <dd className="mt-2 text-xl font-bold tabular-nums">{formatearDias(datos.diasHastaAtencion)}</dd>
        <dd className="mt-1 text-xs text-muted">{muestra(datos.citasConTiempo)}</dd>
      </div>
      <div className="rounded-xl border border-linea bg-papel p-4">
        <dt className="text-sm font-semibold">Satisfacción del paciente</dt>
        <dd className="mt-2 text-xl font-bold tabular-nums">
          {satisfaccion.promedio === null ? 'Sin datos' : decimal.format(satisfaccion.promedio) + ' de 5'}
        </dd>
        <dd className="mt-1 text-xs text-muted">
          {numero.format(satisfaccion.respuestas)} {satisfaccion.respuestas === 1 ? 'respuesta' : 'respuestas'}
        </dd>
      </div>
    </dl>
  </section>
}

function DesgloseCitas({ filas }: { filas: FilaReporteCitas[] }) {
  return <section className="tarjeta" aria-labelledby="desglose-citas">
    <div className="tarjeta-cabecera">
      <ChartColumn size={20} aria-hidden /><h3 id="desglose-citas" className="reporte-titulo-desglose">Desglose por especialidad y modalidad</h3>
    </div>
    {!filas.length ? <div className="tarjeta-cuerpo"><p className="text-sm text-muted">No hay citas en este rango.</p></div> :
      <div className="tabla-scroll" tabIndex={0} role="region" aria-labelledby="desglose-citas">
        <table className="tabla">
          <thead><tr>
            <th scope="col">Especialidad</th><th scope="col">Modalidad</th>
            {estados.map(({ id, etiqueta }) => <th key={id} scope="col" className="text-right">{etiqueta}</th>)}
            {tasas.map(({ id, etiqueta }) => <th key={id} scope="col" className="text-right">{etiqueta}</th>)}
            <th scope="col" className="text-right">Tiempo promedio</th>
          </tr></thead>
          <tbody>{filas.map(fila => <tr key={fila.especialidadId + ':' + fila.modalidad}>
            <th scope="row">{fila.especialidad}</th><td>{nombreModalidad[fila.modalidad]}</td>
            {estados.map(({ id }) => <td key={id} className="text-right tabular-nums">{numero.format(fila[id])}</td>)}
            {tasas.map(({ id }) => <td key={id} className="text-right tabular-nums">{formatearTasa(fila.indicadores[id])}</td>)}
            <td className="text-right tabular-nums">{formatearDias(fila.indicadores.diasHastaAtencion)}
              {fila.indicadores.citasConTiempo > 0 && <small>{muestra(fila.indicadores.citasConTiempo)}</small>}
            </td>
          </tr>)}</tbody>
        </table>
      </div>}
  </section>
}
