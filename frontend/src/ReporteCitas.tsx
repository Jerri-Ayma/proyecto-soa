import { useEffect, useState, type FormEvent } from 'react'
import { CalendarCheck, CalendarDays, CalendarX, ChartColumn, Search } from 'lucide-react'
import { mensaje, nombreModalidad, type FilaReporteCitas, type PortalApi, type ReporteCitas as DatosReporte } from './api'
import { Encabezado } from './Encabezado'
import { fechaCita, hoyEnLima } from './time'
import { Aviso, Cargando } from './ui'

type Rango = { desde: string; hasta: string }
type Resultado = DatosReporte | { error: string }

const indicadores = [
  { id: 'programadas', etiqueta: 'Programadas', icono: CalendarDays, color: 'bg-papel text-violeta' },
  { id: 'atendidas', etiqueta: 'Atendidas', icono: CalendarCheck, color: 'bg-emerald-50 text-emerald-800' },
  { id: 'canceladas', etiqueta: 'Canceladas', icono: CalendarX, color: 'bg-rose-50 text-rose-800' },
] as const
const numero = new Intl.NumberFormat('es-PE')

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
    api.reporteCitas(rango, controller.signal)
      .then(reporte => { if (!controller.signal.aborted) setResultado(reporte) })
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
    <Encabezado titulo="Reportes de citas" descripcion="Consulta los estados de las citas por fecha del turno, especialidad y modalidad." />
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
        <section className="space-y-4" aria-labelledby="resumen-reporte" aria-live="polite">
          <h2 id="resumen-reporte" className="text-sm font-semibold">
            Del {fechaCita(rango.desde + 'T00:00:00')} al {fechaCita(rango.hasta + 'T00:00:00')}
          </h2>
          <dl className="grid gap-4 sm:grid-cols-3">
            {indicadores.map(({ id, etiqueta, icono: Icono, color }) =>
              <div key={id} className="tarjeta flex items-center gap-4 p-5">
                <div className={'grid size-11 shrink-0 place-items-center rounded-xl ' + color}><Icono size={21} aria-hidden /></div>
                <div>
                  <dt className="text-sm font-medium text-muted">{etiqueta}</dt>
                  <dd className="font-display text-3xl font-extrabold tabular-nums">{numero.format(resultado.resumen[id])}</dd>
                </div>
              </div>
            )}
          </dl>
          <DesgloseCitas filas={resultado.desglose} />
        </section>}
  </>
}

function DesgloseCitas({ filas }: { filas: FilaReporteCitas[] }) {
  return <section className="tarjeta" aria-labelledby="desglose-citas">
    <div className="tarjeta-cabecera">
      <ChartColumn size={20} aria-hidden /><h3 id="desglose-citas">Desglose por especialidad y modalidad</h3>
    </div>
    {!filas.length ? <div className="tarjeta-cuerpo"><p className="text-sm text-muted">No hay citas en este rango.</p></div> :
      <div className="tabla-scroll" tabIndex={0} role="region" aria-labelledby="desglose-citas">
        <table className="tabla">
          <thead><tr>
            <th scope="col">Especialidad</th><th scope="col">Modalidad</th>
            {indicadores.map(({ id, etiqueta }) => <th key={id} scope="col" className="text-right">{etiqueta}</th>)}
          </tr></thead>
          <tbody>{filas.map(fila => <tr key={fila.especialidadId + ':' + fila.modalidad}>
            <th scope="row">{fila.especialidad}</th><td>{nombreModalidad[fila.modalidad]}</td>
            {indicadores.map(({ id }) => <td key={id} className="text-right tabular-nums">{numero.format(fila[id])}</td>)}
          </tr>)}</tbody>
        </table>
      </div>}
  </section>
}
