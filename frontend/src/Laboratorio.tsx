import { useEffect, useState, type FormEvent } from 'react'
import { TestTube } from 'lucide-react'
import { mensaje, type ExamenPendiente, type PortalApi } from './api'
import { Encabezado } from './Encabezado'
import { fechaHora } from './time'
import { Aviso, Cargando, Modal } from './ui'

type Carga = { pendientes: ExamenPendiente[] } | { error: string }

export default function Laboratorio({ api }: { api: PortalApi }) {
  const [carga, setCarga] = useState<Carga | null>(null)
  const [version, actualizar] = useState(0)
  const [seleccion, setSeleccion] = useState<ExamenPendiente | null>(null)
  const [aviso, setAviso] = useState('')

  useEffect(() => {
    const controller = new AbortController()
    api.examenesPendientes(controller.signal).then(pendientes => {
      if (!controller.signal.aborted) setCarga({ pendientes })
    }).catch(error => {
      if (!controller.signal.aborted) setCarga({ error: mensaje(error) })
    })
    return () => controller.abort()
  }, [api, version])

  function recargar() {
    setCarga(null)
    actualizar(v => v + 1)
  }

  return <>
    <Encabezado titulo="Laboratorio" descripcion="Consulta las solicitudes pendientes y registra los resultados de prueba." />
    {aviso && <div className="mb-5"><Aviso exito>{aviso}</Aviso></div>}
    <section className="tarjeta" aria-labelledby="solicitudes-laboratorio">
      <div className="tarjeta-cabecera flex-wrap">
        <TestTube size={20} aria-hidden /><h2 id="solicitudes-laboratorio">Solicitudes pendientes</h2>
        <button type="button" className="boton boton-secundario ml-auto" onClick={recargar} disabled={!carga}>Actualizar</button>
      </div>
      {!carga ? <Cargando texto="Consultando solicitudes…" /> :
        'error' in carga ? <div className="tarjeta-cuerpo"><Aviso>{carga.error}</Aviso></div> :
        !carga.pendientes.length ? <div className="vacio"><h3>No hay solicitudes pendientes</h3></div> :
          <div className="tabla-scroll"><table className="tabla">
            <thead><tr><th scope="col">Solicitud</th><th scope="col">Paciente</th><th scope="col">Examen</th>
              <th scope="col">Fecha de solicitud</th><th scope="col"><span className="sr-only">Acciones</span></th></tr></thead>
            <tbody>{carga.pendientes.map(examen => <tr key={examen.id}>
              <th scope="row">EXA-{examen.id}</th><td>{examen.paciente}<small>DNI {examen.dni}</small></td>
              <td>{examen.nombre}</td><td>{fechaHora(examen.solicitadoEn)}</td>
              <td><button type="button" className="boton boton-secundario"
                aria-label={`Registrar resultado EXA-${examen.id}`} onClick={() => setSeleccion(examen)}>
                Registrar resultado
              </button></td>
            </tr>)}</tbody>
          </table></div>}
    </section>
    {seleccion && <RegistrarResultado api={api} examen={seleccion}
      cerrar={() => { setSeleccion(null); recargar() }}
      guardado={() => {
        setAviso(`Resultado de EXA-${seleccion.id} registrado.`)
        setSeleccion(null)
        recargar()
      }} />}
  </>
}

function RegistrarResultado({ api, examen, cerrar, guardado }: {
  api: PortalApi; examen: ExamenPendiente; cerrar: () => void; guardado: () => void
}) {
  const [ocupado, setOcupado] = useState(false)
  const [error, setError] = useState('')

  async function guardar(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    if (ocupado) return
    const resultado = String(new FormData(e.currentTarget).get('resultado') ?? '').trim()
    if (!resultado) { setError('Ingresa un resultado de prueba.'); return }
    setOcupado(true)
    setError('')
    try {
      await api.registrarResultado(examen.id, resultado)
      guardado()
    } catch (err) { setError(mensaje(err)) }
    finally { setOcupado(false) }
  }

  return <Modal titulo="Registrar resultado" cerrar={cerrar} ocupado={ocupado}>
    <form className="modal-cuerpo" onSubmit={guardar}>
      <p className="text-sm text-muted break-words">EXA-{examen.id} · {examen.paciente} · {examen.nombre}</p>
      <label className="campo"><span>Resultado ficticio</span>
        <textarea name="resultado" maxLength={4000} rows={5} required autoFocus disabled={ocupado} />
      </label>
      {error && <Aviso>{error}</Aviso>}
      <div className="modal-acciones">
        <button type="button" className="boton boton-secundario" onClick={cerrar} disabled={ocupado}>Volver</button>
        <button className="boton boton-primario" disabled={ocupado}>{ocupado ? 'Guardando…' : 'Guardar resultado'}</button>
      </div>
    </form>
  </Modal>
}
