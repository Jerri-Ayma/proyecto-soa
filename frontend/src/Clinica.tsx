import DerivacionesConsulta from './DerivacionesConsulta'
import { useEffect, useRef, useState, type FormEvent } from 'react'
import { CalendarDays, ClipboardList, FilePlus2, Stethoscope, UserRound, Video } from 'lucide-react'
import { mensaje, nombreModalidad, type Cita, type Consulta, type Especialidad, type Paciente, type PortalApi } from './api'
import { Encabezado } from './Encabezado'
import { BuscarConsultas } from './BuscarConsultas'
import { EstadoPagoCita } from './EstadoPagoCita'
import { BuscarPaciente } from './Pacientes'
import { RecetaConsulta } from './Receta'
import ExamenesConsulta from './ExamenesConsulta'
import { fechaCita, fechaHora, horaCita } from './time'
import { Aviso, Cargando, Modal } from './ui'

type IdentidadPaciente = Pick<Paciente, 'id' | 'dni' | 'nombres' | 'apellidos'>

export default function Clinica({ api }: { api: PortalApi }) {
  const [historia, seleccionar] = useState<{ paciente: IdentidadPaciente; consultaId?: number } | null>(null)

  return <>
    <Encabezado titulo="Atención médica" descripcion="Consulta la historia del paciente y registra la atención de sus citas pagadas." />
    <div hidden={historia !== null}>
      {!historia && <div className="mb-5 max-w-[700px]">
        <BuscarPaciente api={api} paciente={null} seleccionar={paciente => seleccionar(paciente ? { paciente } : null)}
          permitirRegistro={false} />
      </div>}
      <BuscarConsultas api={api} abrir={resultado => seleccionar({
        paciente: { id: resultado.pacienteId, dni: resultado.dni, nombres: resultado.nombres, apellidos: resultado.apellidos },
        consultaId: resultado.consultaId,
      })} />
    </div>
    {historia && <HistoriaPaciente api={api} paciente={historia.paciente} consultaId={historia.consultaId}
      volver={() => seleccionar(null)} />}
  </>
}

function HistoriaPaciente({ api, paciente, consultaId, volver }: {
  api: PortalApi; paciente: IdentidadPaciente; consultaId?: number; volver: () => void
}) {
  const [consultas, setConsultas] = useState<Consulta[]>([])
  const [citas, setCitas] = useState<Cita[]>([])
  const [especialidades, setEspecialidades] = useState<Especialidad[]>([])
  const [carga, setCarga] = useState({ cargando: true, error: '' })
  const [version, actualizar] = useState(0)
  const [seleccion, setSeleccion] = useState<{ cita: Cita; vista: 'sala' | 'consulta' } | null>(null)
  const [noticia, setNoticia] = useState('')

  useEffect(() => {
    const controller = new AbortController()
    setCarga({ cargando: true, error: '' })
    const signal = controller.signal
    Promise.all([api.historia(paciente.id, signal), api.citasPaciente(paciente.id, signal), api.especialidades(signal)])
      .then(([historia, agenda, catalogo]) => {
        if (signal.aborted) return
        setConsultas(historia.consultas)
        setCitas(agenda.filter(cita => cita.estado === 'PROGRAMADA'))
        setEspecialidades(catalogo)
        setCarga({ cargando: false, error: '' })
      })
      .catch(error => {
        if (!signal.aborted) setCarga({ cargando: false, error: mensaje(error) })
      })
    return () => controller.abort()
  }, [api, paciente.id, version])

  return <>
    <section className="tarjeta paciente-banda" aria-label="Paciente seleccionado">
      <span className="ficha-avatar"><UserRound size={21} aria-hidden /></span>
      <div><strong>{paciente.nombres} {paciente.apellidos}</strong><span>DNI {paciente.dni}</span></div>
      <button type="button" className="boton boton-secundario ml-auto" onClick={volver}>
        {consultaId === undefined ? 'Cambiar paciente' : 'Volver a la búsqueda'}
      </button>
    </section>
    {noticia && <div className="mb-5"><Aviso exito>{noticia}</Aviso></div>}
    {carga.cargando ? <Cargando texto="Consultando historia y citas…" /> : carga.error ? <div className="tarjeta tarjeta-cuerpo space-y-3">
      <Aviso>{carga.error}</Aviso>
      <button type="button" className="boton boton-secundario" onClick={() => actualizar(v => v + 1)}>Volver a cargar</button>
    </div> : <div className="space-y-5">
      <section className="tarjeta" aria-labelledby="citas-clinica">
        <div className="tarjeta-cabecera flex-wrap"><CalendarDays size={20} aria-hidden /><h2 id="citas-clinica">Citas programadas</h2>
          <button type="button" className="boton boton-secundario ml-auto" onClick={() => actualizar(v => v + 1)}>
            Actualizar citas
          </button>
        </div>
        {citas.length > 0 ? <div className="tabla-scroll"><table className="tabla">
          <thead><tr><th scope="col">Reserva</th><th scope="col">Especialidad</th><th scope="col">Modalidad</th><th scope="col">Fecha y hora</th>
            <th scope="col">Pago</th><th scope="col"><span className="sr-only">Acciones</span></th></tr></thead>
          <tbody>{citas.map(cita => <tr key={cita.id}>
            <th scope="row">{cita.codigoReserva}</th>
            <td>{especialidades.find(e => e.id === cita.especialidadId)?.nombre ?? 'Especialidad ' + cita.especialidadId}</td>
            <td>{nombreModalidad[cita.modalidad]}</td>
            <td>{fechaCita(cita.inicio)}<small>{horaCita(cita.inicio)}</small></td>
            <td><EstadoPagoCita cita={cita} /></td>
            <td>{cita.pagoRegistrado ? <div className="acciones-tabla">
              {cita.modalidad === 'TELECONSULTA' ?
                <button type="button" className="boton boton-primario" aria-label={'Abrir sala ' + cita.codigoReserva}
                  onClick={() => setSeleccion({ cita, vista: 'sala' })}>
                  <Video size={16} aria-hidden />Abrir sala
                </button> :
                <button type="button" className="boton boton-primario" aria-label={'Registrar consulta ' + cita.codigoReserva}
                  onClick={() => setSeleccion({ cita, vista: 'consulta' })}>
                  <FilePlus2 size={16} aria-hidden />Registrar consulta
                </button>}
            </div> : <span className="text-sm text-muted">Registrar pago en Caja</span>}</td>
          </tr>)}</tbody>
        </table></div> : <div className="vacio">
          <span className="vacio-icono"><CalendarDays size={27} aria-hidden /></span>
          <h3>El paciente no tiene citas programadas</h3>
          <p>Recepción puede reservar un turno desde Citas.</p>
        </div>}
      </section>
      <section className="tarjeta" aria-labelledby="historia-titulo">
        <div className="tarjeta-cabecera"><ClipboardList size={20} aria-hidden /><h2 id="historia-titulo">Historia clínica</h2></div>
        {consultas.length > 0 ? <div className="historia-lista">
          {consultas.map(consulta => <DetalleConsulta key={consulta.id} api={api} consulta={consulta}
            abrirAlCargar={consulta.id === consultaId} />)}
        </div> : <div className="vacio">
          <span className="vacio-icono"><Stethoscope size={27} aria-hidden /></span>
          <h3>Todavía no hay consultas registradas</h3>
          <p>La historia aparecerá aquí al guardar la primera atención.</p>
        </div>}
      </section>
    </div>}
    {seleccion?.vista === 'sala' && <SalaTeleconsulta cita={seleccion.cita} paciente={paciente}
      cerrar={() => setSeleccion(null)} continuar={() => setSeleccion({ cita: seleccion.cita, vista: 'consulta' })} />}
    {seleccion?.vista === 'consulta' && <RegistrarConsulta api={api} cita={seleccion.cita} cerrar={() => {
      setSeleccion(null)
      actualizar(v => v + 1)
    }} guardada={() => {
      setNoticia('Consulta registrada. La cita ' + seleccion.cita.codigoReserva + ' quedó atendida.')
      setSeleccion(null)
      actualizar(v => v + 1)
    }} />}
  </>
}

function DetalleConsulta({ api, consulta, abrirAlCargar }: {
  api: PortalApi; consulta: Consulta; abrirAlCargar: boolean
}) {
  const [abierta, setAbierta] = useState(abrirAlCargar)
  const resumen = useRef<HTMLElement>(null)
  useEffect(() => {
    if (abrirAlCargar) resumen.current?.focus()
  }, [abrirAlCargar])

  return <details open={abierta} onToggle={e => setAbierta(e.currentTarget.open)}>
    <summary ref={resumen}>{consulta.motivo} <small>CITA-{consulta.citaId} · {fechaHora(consulta.registradaEn)}</small></summary>
    <dl className="historia-detalle">
      <div><dt>Médico</dt><dd>{consulta.medico}</dd></div>
      <div><dt>Modalidad</dt><dd>{nombreModalidad[consulta.modalidad]}</dd></div>
      <div><dt>Diagnóstico</dt><dd>{consulta.diagnostico}</dd></div>
      {consulta.sintomas && <div><dt>Síntomas</dt><dd>{consulta.sintomas}</dd></div>}
      {consulta.observaciones && <div><dt>Observaciones</dt><dd>{consulta.observaciones}</dd></div>}
    </dl>
    {abierta && <>
      <RecetaConsulta api={api} consulta={consulta} />
      <ExamenesConsulta api={api} consulta={consulta} />
      <DerivacionesConsulta api={api} consulta={consulta} />
    </>}
  </details>
}

function SalaTeleconsulta({ cita, paciente, cerrar, continuar }: {
  cita: Cita; paciente: IdentidadPaciente; cerrar: () => void; continuar: () => void
}) {
  return <Modal titulo="Sala de demostración" cerrar={cerrar}>
    <div className="modal-cuerpo">
      <div className="rounded-xl border border-linea bg-papel px-4 py-6 text-center">
        <Video className="mx-auto mb-3 text-violeta" size={30} aria-hidden />
        <p className="font-semibold">{paciente.nombres} {paciente.apellidos}</p>
        <p className="mt-1 text-sm text-muted">{cita.codigoReserva} · {fechaCita(cita.inicio)} · {horaCita(cita.inicio)}</p>
      </div>
      <p className="text-sm text-muted">La sala simula una teleconsulta. Aquí puedes continuar al registro de la atención.</p>
      <div className="modal-acciones">
        <button type="button" className="boton boton-secundario" onClick={cerrar}>Cerrar sala</button>
        <button type="button" className="boton boton-primario" onClick={continuar}>Registrar consulta</button>
      </div>
    </div>
  </Modal>
}

function RegistrarConsulta({ api, cita, cerrar, guardada }: {
  api: PortalApi; cita: Cita; cerrar: () => void; guardada: () => void
}) {
  const [error, setError] = useState('')
  const [ocupado, setOcupado] = useState(false)

  async function guardar(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    if (ocupado) return
    const form = new FormData(e.currentTarget)
    const texto = (campo: string) => String(form.get(campo) || '').trim()
    const motivo = texto('motivo')
    const diagnostico = texto('diagnostico')
    if (!motivo || !diagnostico) { setError('Completa el motivo y el diagnóstico.'); return }
    setOcupado(true)
    setError('')
    try {
      await api.registrarConsulta(cita, { motivo, diagnostico, sintomas: texto('sintomas') || null,
        observaciones: texto('observaciones') || null })
      guardada()
    } catch (err) { setError(mensaje(err)) }
    finally { setOcupado(false) }
  }

  return <Modal titulo="Registrar consulta" cerrar={cerrar} ocupado={ocupado}>
    <form className="modal-cuerpo" onSubmit={guardar}>
      <p className="muted">{cita.codigoReserva} · {nombreModalidad[cita.modalidad]} · {fechaCita(cita.inicio)} · {horaCita(cita.inicio)}</p>
      <label className="campo"><span>Motivo de consulta</span><input name="motivo" required maxLength={200} disabled={ocupado} autoFocus /></label>
      <label className="campo"><span>Síntomas <small>(opcional)</small></span><textarea name="sintomas" maxLength={2000} disabled={ocupado} /></label>
      <label className="campo"><span>Diagnóstico</span><textarea name="diagnostico" maxLength={1000} required disabled={ocupado} /></label>
      <label className="campo"><span>Observaciones <small>(opcional)</small></span><textarea name="observaciones" maxLength={2000} disabled={ocupado} /></label>
      {error && <Aviso>{error}</Aviso>}
      <div className="modal-acciones">
        <button type="button" className="boton boton-secundario" onClick={cerrar} disabled={ocupado}>Volver</button>
        <button className="boton boton-primario" disabled={ocupado}>{ocupado ? 'Guardando…' : 'Guardar y marcar atendida'}</button>
      </div>
    </form>
  </Modal>
}
