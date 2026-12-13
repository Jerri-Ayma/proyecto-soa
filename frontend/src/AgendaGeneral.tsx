import { useEffect, useState, type FormEvent } from 'react'
import { CalendarDays, Search } from 'lucide-react'
import { mensaje, type Cita, type CitaAgenda, type Especialidad, type FiltrosAgenda, type PortalApi } from './api'
import { Encabezado } from './Encabezado'
import { estadosCita } from './estadosCita'
import { fechaCita, horaCita, hoyEnLima } from './time'
import { Aviso, Cargando } from './ui'

export default function AgendaGeneral({ api }: { api: PortalApi }) {
  const [consulta, consultar] = useState<FiltrosAgenda>(() => ({ fecha: hoyEnLima() }))
  const [cargando, setCargando] = useState(true)
  const [especialidades, setEspecialidades] = useState<Especialidad[]>([])
  const [resultado, setResultado] = useState<{ citas: CitaAgenda[] } | { error: string } | null>(null)

  useEffect(() => {
    const controller = new AbortController()
    Promise.all([api.agendaGeneral(consulta, controller.signal), api.especialidades(controller.signal)])
      .then(([citas, especialidades]) => {
        if (!controller.signal.aborted) {
          setEspecialidades(especialidades)
          setResultado({ citas })
          setCargando(false)
        }
      })
      .catch(error => {
        if (!controller.signal.aborted) { setResultado({ error: mensaje(error) }); setCargando(false) }
      })
    return () => controller.abort()
  }, [api, consulta])

  function filtrar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault()
    const formulario = new FormData(evento.currentTarget)
    const fecha = String(formulario.get('fecha'))
    const especialidadId = String(formulario.get('especialidadId'))
    const estado = String(formulario.get('estado')) as Cita['estado'] | ''
    setCargando(true)
    consultar({ fecha, ...(especialidadId && { especialidadId }), ...(estado && { estado }) })
  }

  return <>
    <Encabezado titulo="Agenda general" descripcion="Consulta las citas de Recepción por fecha, especialidad y estado." />
    <section className="tarjeta mb-5" aria-labelledby="filtros-agenda-general">
      <div className="tarjeta-cabecera"><Search size={20} aria-hidden /><h2 id="filtros-agenda-general">Filtrar citas</h2></div>
      <form className="tarjeta-cuerpo grid gap-3 sm:grid-cols-2 lg:grid-cols-[1fr_1fr_1fr_auto] lg:items-end" onSubmit={filtrar}>
        <label className="campo min-w-0"><span>Fecha</span>
          <input name="fecha" type="date" required min="0001-01-01" max="9999-12-31" defaultValue={consulta.fecha} />
        </label>
        <label className="campo min-w-0"><span id="agenda-especialidad">Especialidad</span>
          <select name="especialidadId" aria-labelledby="agenda-especialidad">
            <option value="">Todas las especialidades</option>
            {especialidades.map(item => <option key={item.id} value={item.id}>{item.nombre}</option>)}
          </select>
        </label>
        <label className="campo min-w-0"><span id="agenda-estado">Estado</span>
          <select name="estado" aria-labelledby="agenda-estado">
            <option value="">Todos los estados</option>
            {Object.entries(estadosCita).map(([id, item]) => <option key={id} value={id}>{item.etiqueta}</option>)}
          </select>
        </label>
        <button className="boton boton-primario"><Search size={17} aria-hidden />Consultar</button>
      </form>
    </section>
    {cargando || resultado === null ? <Cargando texto="Consultando citas…" /> :
      'error' in resultado ? <Aviso>{resultado.error}</Aviso> :
        <section className="tarjeta" aria-labelledby="agenda-del-dia">
          <div className="tarjeta-cabecera"><CalendarDays size={20} aria-hidden />
            <h2 id="agenda-del-dia">Citas del {fechaCita(consulta.fecha + 'T00:00:00')}</h2>
          </div>
          {resultado.citas.length === 0 ? <div className="vacio"><h3>No hay citas para los filtros seleccionados</h3></div> :
            <div className="tabla-scroll">
              <table className="tabla">
                <thead><tr><th scope="col">Hora</th><th scope="col">Reserva</th><th scope="col">Paciente</th>
                  <th scope="col">Especialidad</th><th scope="col">Estado</th></tr></thead>
                <tbody>{resultado.citas.map(cita => <tr key={cita.id}>
                  <td>{horaCita(cita.inicio)}</td><th scope="row">{cita.codigoReserva}</th>
                  <td>{cita.paciente}</td><td>{cita.especialidad}</td>
                  <td><span className={'estado ' + estadosCita[cita.estado].estilo}>{estadosCita[cita.estado].etiqueta}</span></td>
                </tr>)}</tbody>
              </table>
            </div>}
        </section>}
  </>
}
