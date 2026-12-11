import { useEffect, useState, type FormEvent } from 'react'
import { Plus, TestTube } from 'lucide-react'
import { mensaje, type Consulta, type Examen, type PortalApi } from './api'
import { fechaHora } from './time'
import { Aviso, Cargando, Modal } from './ui'

type Carga = { examenes: Examen[] } | { error: string }

export default function ExamenesConsulta({ api, consulta }: { api: PortalApi; consulta: Consulta }) {
  const [carga, setCarga] = useState<Carga | null>(null)
  const [version, actualizar] = useState(0)
  const [solicitando, setSolicitando] = useState(false)
  const [aviso, setAviso] = useState('')
  const { pacienteId, id } = consulta

  useEffect(() => {
    const controller = new AbortController()
    api.examenesConsulta(pacienteId, id, controller.signal).then(examenes => {
      if (!controller.signal.aborted) setCarga({ examenes })
    }).catch(error => {
      if (!controller.signal.aborted) setCarga({ error: mensaje(error) })
    })
    return () => controller.abort()
  }, [api, pacienteId, id, version])

  function recargar() {
    setCarga(null)
    actualizar(v => v + 1)
  }

  return <section className="receta-panel" aria-label="Exámenes de laboratorio">
    <div className="receta-cabecera">
      <div className="flex items-center gap-2.5"><TestTube size={18} aria-hidden /><h3>Exámenes de laboratorio</h3></div>
      <div className="flex flex-wrap gap-2">
        <button type="button" className="boton boton-secundario" disabled={!carga} onClick={recargar}>Actualizar exámenes</button>
        <button type="button" className="boton boton-secundario" onClick={() => setSolicitando(true)}>
          <Plus size={16} aria-hidden />Solicitar examen
        </button>
      </div>
    </div>
    {aviso && <div className="mb-3"><Aviso exito>{aviso}</Aviso></div>}
    {!carga ? <Cargando texto="Consultando exámenes…" /> :
      'error' in carga ? <Aviso>{carga.error}</Aviso> :
      !carga.examenes.length ? <p className="text-muted">Aún no hay exámenes solicitados.</p> :
        <ul className="space-y-2">
          {carga.examenes.map(examen => <li key={examen.id} className="rounded-lg border border-linea bg-white p-3">
            <div className="flex flex-wrap items-start justify-between gap-2">
              <div><h4 className="font-semibold wrap-break-word">{examen.nombre}</h4>
                <p className="text-xs text-muted">EXA-{examen.id} · Solicitado por {examen.solicitadoPor} · {fechaHora(examen.solicitadoEn)}</p>
              </div>
              <span className={'estado ' + (examen.resultado ? 'estado-atendido' : 'estado-activo')}>
                {examen.resultado ? 'Resultado registrado' : 'Pendiente'}
              </span>
            </div>
            {examen.resultado && <div className="mt-3">
              <p className="text-xs font-semibold text-muted">Resultado ficticio</p>
              <p className="mt-1 whitespace-pre-wrap wrap-break-word">{examen.resultado}</p>
              {examen.registradoEn && <p className="mt-2 text-xs text-muted">
                Registrado por {examen.registradoPor} · {fechaHora(examen.registradoEn)}
              </p>}
            </div>}
          </li>)}
        </ul>}
    {solicitando && <SolicitarExamen api={api} consulta={consulta} cerrar={() => setSolicitando(false)}
      guardado={examen => {
        setSolicitando(false)
        setAviso(`Solicitud EXA-${examen.id} registrada.`)
        recargar()
      }} />}
  </section>
}

function SolicitarExamen({ api, consulta, cerrar, guardado }: {
  api: PortalApi; consulta: Consulta; cerrar: () => void; guardado: (examen: Examen) => void
}) {
  const [ocupado, setOcupado] = useState(false)
  const [error, setError] = useState('')

  async function guardar(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    if (ocupado) return
    const nombre = String(new FormData(e.currentTarget).get('nombre') ?? '').trim()
    if (!nombre) { setError('Ingresa el nombre del examen.'); return }
    setOcupado(true)
    setError('')
    try { guardado(await api.solicitarExamen(consulta.pacienteId, consulta.id, nombre)) }
    catch (err) { setError(mensaje(err)) }
    finally { setOcupado(false) }
  }

  return <Modal titulo="Solicitar examen" cerrar={cerrar} ocupado={ocupado}>
    <form className="modal-cuerpo" onSubmit={guardar}>
      <label className="campo"><span>Nombre del examen</span>
        <input name="nombre" maxLength={150} required autoFocus disabled={ocupado} placeholder="Ej. Examen de demostración" />
      </label>
      {error && <Aviso>{error}</Aviso>}
      <div className="modal-acciones">
        <button type="button" className="boton boton-secundario" onClick={cerrar} disabled={ocupado}>Volver</button>
        <button className="boton boton-primario" disabled={ocupado}>{ocupado ? 'Guardando…' : 'Enviar solicitud'}</button>
      </div>
    </form>
  </Modal>
}
