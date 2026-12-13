import { useEffect, useState, type FormEvent } from 'react'
import { CalendarDays, CalendarPlus, Clock3, Mail, Pencil, UserRound, UserRoundX, XCircle } from 'lucide-react'
import { ApiError, mensaje, nombreModalidad, type Cita, type Especialidad, type Modalidad, type Paciente, type PortalApi } from './api'
import { Encabezado } from './Encabezado'
import { EstadoPagoCita } from './EstadoPagoCita'
import { estadosCita } from './estadosCita'
import { fechaCita, horaCita, horaCorta, hoyEnLima, sePuedeEditar, turnoTerminado } from './time'
import { Aviso, Cargando, Modal } from './ui'

const filtros = ['Todas', 'Programadas', 'Atendidas', 'Canceladas', 'Inasistencias'] as const
type Filtro = (typeof filtros)[number]
type Cierre = { cita: Cita; accion: 'cancelar' | 'inasistencia' }
export default function Citas({ api, paciente, abrirReserva, volver }: {
  api: PortalApi; paciente: Paciente; abrirReserva: boolean; volver: () => void
}) {
  const [citas, setCitas] = useState<Cita[]>([])
  const [especialidades, setEspecialidades] = useState<Especialidad[]>([])
  const [consulta, setConsulta] = useState({ cargando: true, error: '' })
  const [version, actualizar] = useState(0)
  const [filtro, setFiltro] = useState<Filtro>('Todas')
  const [edicion, setEdicion] = useState<Cita | 'nueva' | null>(abrirReserva && paciente.activo ? 'nueva' : null)
  const [cierre, setCierre] = useState<Cierre | null>(null)
  const [noticia, setNoticia] = useState('')
  const [envio, setEnvio] = useState({ pendiente: false, error: '' })

  async function reenviar(cita: Cita) {
    setNoticia('')
    setEnvio({ pendiente: true, error: '' })
    try {
      await api.reenviarConfirmacion(cita.id)
      setNoticia('Confirmación de ' + cita.codigoReserva + ' en cola para Correo de prueba.')
      setEnvio({ pendiente: false, error: '' })
    } catch (error) {
      setEnvio({ pendiente: false, error: mensaje(error) })
    }
  }

  useEffect(() => {
    const controller = new AbortController()
    setConsulta({ cargando: true, error: '' })
    Promise.all([api.citasPaciente(paciente.id, controller.signal), api.especialidades(controller.signal)])
      .then(([historial, catalogo]) => {
        if (controller.signal.aborted) return
        setCitas(historial)
        setEspecialidades(catalogo)
        setConsulta({ cargando: false, error: '' })
      })
      .catch(error => {
        if (!controller.signal.aborted) setConsulta({ cargando: false, error: mensaje(error) })
      })
    return () => controller.abort()
  }, [api, paciente.id, version])

  const visibles = citas.filter(cita => filtro === 'Todas' || filtro === estadosCita[cita.estado].filtro)

  return <>
    <Encabezado titulo="Citas" descripcion="Reserva y gestiona los turnos del paciente seleccionado."
      accion={paciente.activo ? <button type="button" className="boton boton-primario" onClick={() => setEdicion('nueva')} disabled={!especialidades.length}>
        <CalendarPlus size={18} aria-hidden />Reservar cita
      </button> : undefined} />
    <section className="tarjeta paciente-banda" aria-label="Paciente seleccionado">
      <span className="ficha-avatar"><UserRound size={21} aria-hidden /></span>
      <div><strong>{paciente.nombres} {paciente.apellidos}</strong><span>DNI {paciente.dni}</span></div>
      {!paciente.activo && <span className="estado estado-cancelado">Ficha inactiva</span>}
      <button type="button" className="boton boton-secundario ml-auto" onClick={volver}>Cambiar paciente</button>
    </section>
    {envio.error && <div className="mb-5"><Aviso>{envio.error}</Aviso></div>}
    {noticia && <div className="mb-5"><Aviso exito>{noticia}</Aviso></div>}
    <section className="tarjeta agenda" aria-labelledby="agenda-titulo">
      <div className="agenda-cabecera">
        <div className="tarjeta-cabecera"><CalendarDays size={20} aria-hidden /><h2 id="agenda-titulo">Citas del paciente</h2></div>
        <div className="filtros min-w-0 flex-wrap" role="group" aria-label="Filtrar citas">
          {filtros.map(opcion => <button type="button" key={opcion} aria-pressed={filtro === opcion} onClick={() => setFiltro(opcion)}>{opcion}</button>)}
        </div>
        <button type="button" className="boton boton-secundario" disabled={consulta.cargando}
          onClick={() => actualizar(v => v + 1)}>Actualizar citas</button>
      </div>
      {consulta.cargando ? <Cargando texto="Consultando citas…" /> : consulta.error ? <div className="tarjeta-cuerpo space-y-3">
        <Aviso>{consulta.error}</Aviso>
        <button type="button" className="boton boton-secundario" onClick={() => actualizar(v => v + 1)}>Volver a cargar</button>
      </div> : visibles.length ? <div className="tabla-scroll relative">
        <table className="tabla">
          <thead><tr><th scope="col">Reserva</th><th scope="col">Especialidad</th><th scope="col">Modalidad</th><th scope="col">Fecha y hora</th>
            <th scope="col">Estado</th><th scope="col">Pago</th><th scope="col"><span className="sr-only">Acciones</span></th></tr></thead>
          <tbody>{visibles.map(cita => <tr key={cita.id}>
            <th scope="row">{cita.codigoReserva}</th>
            <td>{especialidades.find(e => e.id === cita.especialidadId)?.nombre ?? 'Especialidad ' + cita.especialidadId}</td>
            <td>{nombreModalidad[cita.modalidad]}</td>
            <td><span>{fechaCita(cita.inicio)}</span><small>{horaCita(cita.inicio)}</small></td>
            <td><span className={'estado ' + estadosCita[cita.estado].estilo}>{estadosCita[cita.estado].etiqueta}</span></td>
            <td><EstadoPagoCita cita={cita} /></td>
            <td>{cita.estado === 'PROGRAMADA' && <div className="acciones-tabla">
              {paciente.activo && /@[^@]+[.]test$/i.test(paciente.correo?.trim() ?? '') && sePuedeEditar(cita.inicio) &&
                <button type="button" className="boton-icono" disabled={envio.pendiente} onClick={() => void reenviar(cita)}
                  aria-label={'Reenviar confirmación de ' + cita.codigoReserva} title="Reenviar confirmación">
                  <Mail size={17} aria-hidden />
                </button>}
              {!cita.pagoRegistrado && sePuedeEditar(cita.inicio) && <>
                <button type="button" className="boton-icono" onClick={() => setEdicion(cita)}
                  aria-label={'Reprogramar ' + cita.codigoReserva} title="Reprogramar"><Pencil size={17} aria-hidden /></button>
                <button type="button" className="boton-icono peligro-texto" onClick={() => setCierre({ cita, accion: 'cancelar' })}
                  aria-label={'Cancelar ' + cita.codigoReserva} title="Cancelar"><XCircle size={18} aria-hidden /></button>
              </>}
              {turnoTerminado(cita.inicio) && <button type="button" className="boton boton-secundario"
                aria-label={'Registrar inasistencia de ' + cita.codigoReserva}
                onClick={() => setCierre({ cita, accion: 'inasistencia' })}>
                <UserRoundX size={17} aria-hidden />Marcar inasistencia
              </button>}
            </div>}
            {cita.satisfaccionRegistrada && <span className="text-sm text-muted">Calificación registrada</span>}
            </td>
          </tr>)}</tbody>
        </table>
      </div> : <div className="vacio">
        <span className="vacio-icono"><CalendarDays size={28} strokeWidth={1.6} aria-hidden /></span>
        <h3>{filtro === 'Todas' ? 'El paciente todavía no tiene citas' :
          filtro === 'Inasistencias' ? 'No hay inasistencias registradas' : 'No hay citas ' + filtro.toLowerCase()}</h3>
        {filtro === 'Todas' && paciente.activo && <p>Usa «Reservar cita» para elegir el primer turno.</p>}
      </div>}
    </section>
    {edicion && especialidades.length > 0 && <EditorCita api={api} paciente={paciente} catalogo={especialidades}
      cita={edicion === 'nueva' ? undefined : edicion} cerrar={() => setEdicion(null)}
      guardado={cita => {
        const nueva = edicion === 'nueva'
        setEdicion(null)
        setFiltro('Todas')
        setNoticia((nueva ? 'Reserva confirmada. ' : 'Cita reprogramada. ') + cita.codigoReserva + '. Usa este código para registrar el pago en Caja.')
        actualizar(v => v + 1)
      }} />}
    {cierre && <CerrarCita api={api} cierre={cierre} cerrar={() => setCierre(null)} guardado={() => {
      const codigo = cierre.cita.codigoReserva
      setNoticia(cierre.accion === 'cancelar'
        ? 'Cita ' + codigo + ' cancelada. El turno volvió a estar disponible.'
        : 'Inasistencia registrada para ' + codigo + '.')
      setCierre(null)
      setFiltro('Todas')
      actualizar(v => v + 1)
    }} />}
  </>
}

function EditorCita({ api, paciente, catalogo, cita, cerrar, guardado }: {
  api: PortalApi; paciente: Paciente; catalogo: Especialidad[]; cita?: Cita
  cerrar: () => void; guardado: (cita: Cita) => void
}) {
  const [especialidadId, setEspecialidad] = useState(cita?.especialidadId ?? catalogo[0].id)
  const [modalidad, setModalidad] = useState<Modalidad>(cita?.modalidad ?? 'PRESENCIAL')
  const [fecha, setFecha] = useState(cita?.inicio.slice(0, 10) ?? hoyEnLima())
  const [hora, setHora] = useState(cita ? horaCita(cita.inicio) : '')
  const [turnos, setTurnos] = useState<string[]>([])
  const [cargando, setCargando] = useState(true)
  const [errorTurnos, setErrorTurnos] = useState('')
  const [error, setError] = useState('')
  const [ocupado, setOcupado] = useState(false)
  const [version, actualizar] = useState(0)

  useEffect(() => {
    const controller = new AbortController()
    if (!fecha) return
    setCargando(true)
    setErrorTurnos('')
    api.disponibilidad(especialidadId, fecha, controller.signal).then(horas => {
      if (controller.signal.aborted) return
      const libres = horas.map(horaCorta)
      if (cita?.especialidadId === especialidadId && cita.inicio.slice(0, 10) === fecha && sePuedeEditar(cita.inicio)) {
        libres.push(horaCita(cita.inicio))
      }
      setTurnos([...new Set(libres)].sort())
      setCargando(false)
    }).catch(err => {
      if (controller.signal.aborted) return
      setErrorTurnos(mensaje(err))
      setCargando(false)
    })
    return () => controller.abort()
  }, [api, especialidadId, fecha, cita, version])

  function limpiarTurno() {
    setHora('')
    setTurnos([])
    setError('')
    setErrorTurnos('')
    setCargando(true)
  }

  async function guardar(e: FormEvent) {
    e.preventDefault()
    if (ocupado || cargando || !turnos.includes(hora)) return
    setError('')
    setOcupado(true)
    try {
      const turno = { especialidadId, fecha, hora, modalidad }
      const guardada = cita ? await api.reprogramar(cita.id, turno) : await api.reservar(paciente.id, turno)
      guardado(guardada)
    } catch (err) {
      if (err instanceof ApiError && err.status === 409) {
        setHora('')
        setTurnos([])
        actualizar(v => v + 1)
      }
      setError(mensaje(err))
    } finally { setOcupado(false) }
  }

  return <Modal titulo={cita ? 'Reprogramar cita' : 'Reservar cita'} cerrar={cerrar} ocupado={ocupado}>
    <form onSubmit={guardar} className="modal-cuerpo">
      <p className="muted">{paciente.nombres} {paciente.apellidos} · DNI {paciente.dni}</p>
      <div className="grid gap-4 sm:grid-cols-2">
        <label className="campo"><span>Especialidad</span><select value={especialidadId} disabled={ocupado}
          onChange={e => { limpiarTurno(); setEspecialidad(Number(e.target.value)) }}>
          {catalogo.map(item => <option key={item.id} value={item.id}>{item.nombre}</option>)}
        </select></label>
        <label className="campo"><span>Fecha de la cita</span><input type="date" min={hoyEnLima()} required value={fecha} disabled={ocupado}
          onChange={e => { limpiarTurno(); setFecha(e.target.value) }} /></label>
      </div>
      <label className="campo"><span>Modalidad</span>
        <select value={modalidad} disabled={ocupado} onChange={e => setModalidad(
          e.target.value === 'TELECONSULTA' ? 'TELECONSULTA' : 'PRESENCIAL',
        )}>
          <option value="PRESENCIAL">Presencial</option>
          <option value="TELECONSULTA">Teleconsulta</option>
        </select>
      </label>
      <fieldset className="turnos" disabled={ocupado}>
        <legend>Horarios disponibles <small>Hora de Lima</small></legend>
        {!fecha ? <p className="muted">Elige la fecha de la cita.</p> : cargando ? <Cargando texto="Consultando horarios…" /> :
          errorTurnos ? <div className="space-y-3"><Aviso>{errorTurnos}</Aviso>
            <button type="button" className="boton boton-secundario" onClick={() => actualizar(v => v + 1)}>Volver a cargar</button>
          </div> : turnos.length ? <div className="turnos-grid">
            {turnos.map(libro => <label key={libro} className="turno">
              <input className="sr-only" type="radio" name="hora" value={libro} checked={hora === libro} onChange={() => setHora(libro)} />
              <span><Clock3 size={15} aria-hidden />{libro}</span>
            </label>)}
          </div> : <p className="muted">No hay turnos disponibles para esta fecha.</p>}
      </fieldset>
      {error && <Aviso>{error}</Aviso>}
      <div className="modal-acciones">
        <button type="button" className="boton boton-secundario" onClick={cerrar} disabled={ocupado}>Volver</button>
        <button className="boton boton-primario" disabled={ocupado || cargando || !turnos.includes(hora)}>
          {ocupado ? 'Guardando…' : cita ? 'Guardar cambio' : 'Confirmar reserva'}
        </button>
      </div>
    </form>
  </Modal>
}

function CerrarCita({ api, cierre, cerrar, guardado }: {
  api: PortalApi; cierre: Cierre; cerrar: () => void; guardado: () => void
}) {
  const { cita, accion } = cierre
  const esInasistencia = accion === 'inasistencia'
  const [ocupado, setOcupado] = useState(false)
  const [error, setError] = useState('')
  async function confirmar() {
    if (ocupado) return
    setOcupado(true)
    setError('')
    try {
      await (esInasistencia ? api.registrarInasistencia(cita.id) : api.cancelar(cita.id))
      guardado()
    }
    catch (err) { setError(mensaje(err)) }
    finally { setOcupado(false) }
  }
  return <Modal titulo={(esInasistencia ? 'Registrar inasistencia de ' : 'Cancelar ') + cita.codigoReserva}
    cerrar={cerrar} ocupado={ocupado}>
    <div className="modal-cuerpo">
      {esInasistencia ? <p>Confirma que el paciente faltó al turno del <strong>{fechaCita(cita.inicio)} a las {horaCita(cita.inicio)}</strong>.
        {cita.pagoRegistrado && ' El pago y el comprobante se conservarán.'}</p> :
        <p>El turno del <strong>{fechaCita(cita.inicio)} a las {horaCita(cita.inicio)}</strong> quedará disponible para otra reserva.</p>}
      {error && <Aviso>{error}</Aviso>}
      <div className="modal-acciones">
        <button type="button" className="boton boton-secundario" onClick={cerrar} disabled={ocupado}>Conservar cita</button>
        <button type="button" className="boton boton-peligro" onClick={confirmar} disabled={ocupado}>
          {ocupado ? 'Guardando…' : esInasistencia ? 'Confirmar inasistencia' : 'Cancelar cita'}
        </button>
      </div>
    </div>
  </Modal>
}
