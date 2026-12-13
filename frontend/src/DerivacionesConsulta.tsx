import { useEffect, useState, type FormEvent } from 'react'
import { ArrowRight, Plus } from 'lucide-react'
import { mensaje, type Consulta, type Derivacion, type Especialidad, type PortalApi } from './api'
import { fechaHora } from './time'
import { Aviso, Cargando, Modal } from './ui'

export default function DerivacionesConsulta({ api, consulta }: { api: PortalApi; consulta: Consulta }) {
  const [filas, setFilas] = useState<Derivacion[] | null>(null)
  const [error, setError] = useState('')
  const [nueva, setNueva] = useState(false)

  useEffect(() => {
    const controller = new AbortController()
    api.derivacionesConsulta(consulta.pacienteId, consulta.id, controller.signal)
      .then(datos => { if (!controller.signal.aborted) { setFilas(datos); setError('') } })
      .catch(error => { if (!controller.signal.aborted) setError(mensaje(error)) })
    return () => controller.abort()
  }, [api, consulta.id, consulta.pacienteId])

  return <section className="receta-panel">
    <div className="flex flex-wrap items-center justify-between gap-3">
      <h3 className="flex items-center gap-2 font-semibold"><ArrowRight size={17} aria-hidden /> Derivaciones</h3>
      {filas && <button type="button" className="boton boton-secundario" onClick={() => setNueva(true)}>
        <Plus size={16} aria-hidden /> Registrar derivación
      </button>}
    </div>
    {error ? <Aviso>{error}</Aviso> : !filas ? <Cargando texto="Cargando derivaciones…" /> :
      filas.length === 0 ? <p className="mt-2 text-sm text-muted">Aún no hay derivaciones registradas.</p> :
        <ul className="mt-3 space-y-3">{filas.map(fila => <li key={fila.id} className="rounded-lg border border-linea bg-white p-3">
          <strong>{fila.especialidad}</strong>
          <p className="text-sm whitespace-pre-wrap wrap-break-word">{fila.motivo}</p>
          <p className="text-sm text-muted">Por {fila.medico} · {fechaHora(fila.registradaEn)}</p>
        </li>)}</ul>}
    {nueva && <NuevaDerivacion api={api} consulta={consulta} cerrar={() => setNueva(false)} guardada={fila => {
      setFilas(actual => actual ? [...actual, fila] : [fila])
      setNueva(false)
    }} />}
  </section>
}

function NuevaDerivacion({ api, consulta, cerrar, guardada }: {
  api: PortalApi; consulta: Consulta; cerrar: () => void; guardada: (fila: Derivacion) => void
}) {
  const [especialidades, setEspecialidades] = useState<Especialidad[]>([])
  const [ocupado, setOcupado] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    const controller = new AbortController()
    api.especialidades(controller.signal).then(datos => {
      if (!controller.signal.aborted) setEspecialidades(datos)
    }).catch(error => { if (!controller.signal.aborted) setError(mensaje(error)) })
    return () => controller.abort()
  }, [api])

  async function registrar(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    const datos = new FormData(e.currentTarget)
    const especialidad = Number(datos.get('especialidad'))
    const motivo = String(datos.get('motivo') ?? '').trim()
    if (ocupado || !especialidad || !motivo) return
    setError('')
    setOcupado(true)
    try { guardada(await api.crearDerivacion(consulta.pacienteId, consulta.id, especialidad, motivo)) }
    catch (error) { setError(mensaje(error)) }
    finally { setOcupado(false) }
  }

  return <Modal titulo="Registrar derivación" cerrar={cerrar} ocupado={ocupado}>
    <form className="modal-cuerpo" onSubmit={registrar}>
      <label className="campo"><span>Especialidad de destino</span>
        <select name="especialidad" required disabled={ocupado} defaultValue="">
          <option disabled value="">Selecciona una especialidad</option>
          {especialidades.map(fila => <option key={fila.id} value={fila.id}>{fila.nombre}</option>)}
        </select>
      </label>
      <label className="campo"><span>Motivo de derivación</span>
        <textarea name="motivo" required maxLength={500} disabled={ocupado} />
      </label>
      {error && <Aviso>{error}</Aviso>}
      <div className="modal-acciones">
        <button type="button" className="boton boton-secundario" disabled={ocupado} onClick={cerrar}>Volver</button>
        <button className="boton boton-primario" disabled={ocupado || !especialidades.length}>Guardar derivación</button>
      </div>
    </form>
  </Modal>
}
