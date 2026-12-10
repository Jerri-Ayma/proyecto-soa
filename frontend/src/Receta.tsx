import { useEffect, useState, type FormEvent } from 'react'
import { ClipboardPlus, Pill, Plus, Trash2 } from 'lucide-react'
import { ApiError, mensaje, type Consulta, type Medicamento, type PortalApi, type Receta } from './api'
import { Aviso, Cargando, Modal } from './ui'

const fechaEmision = new Intl.DateTimeFormat('es-PE', {
  dateStyle: 'medium', timeStyle: 'short', timeZone: 'America/Lima',
})

export function RecetaConsulta({ api, consulta }: { api: PortalApi; consulta: Consulta }) {
  const [receta, setReceta] = useState<Receta | null>(null)
  const [cargando, setCargando] = useState(true)
  const [error, setError] = useState('')
  const [version, recargar] = useState(0)
  const [editando, setEditando] = useState(false)
  const [emitida, setEmitida] = useState(false)
  const { pacienteId, id } = consulta

  useEffect(() => {
    const controller = new AbortController()
    setCargando(true)
    setError('')
    api.receta(pacienteId, id, controller.signal).then(({ receta }) => {
      if (controller.signal.aborted) return
      setReceta(receta)
      setCargando(false)
    }).catch(error => {
      if (controller.signal.aborted) return
      setError(mensaje(error))
      setCargando(false)
    })
    return () => controller.abort()
  }, [api, pacienteId, id, version])

  return <section className="receta-panel" aria-label="Receta médica">
    <div className="receta-cabecera">
      <div className="flex items-center gap-2.5"><Pill size={18} aria-hidden /><h3>Receta médica</h3></div>
      {receta && <strong>{receta.codigo}</strong>}
    </div>
    {cargando ? <Cargando texto="Consultando receta…" /> : error ? <div className="space-y-3">
      <Aviso>{error}</Aviso>
      <button className="boton boton-secundario" type="button" onClick={() => recargar(v => v + 1)}>Volver a cargar</button>
    </div> : receta ? <>
      {emitida && <div className="mb-3"><Aviso exito>Receta {receta.codigo} emitida.</Aviso></div>}
      <p className="receta-meta">Emitida por <strong>{receta.medico}</strong> · {fechaEmision.format(new Date(receta.emitidaEn))}</p>
      <ol className="receta-items">
        {receta.medicamentos.map((medicamento, index) => <li key={index}>
          <strong>{medicamento.nombre}</strong>
          <dl>
            <div><dt>Dosis</dt><dd>{medicamento.dosis}</dd></div>
            <div><dt>Frecuencia</dt><dd>{medicamento.frecuencia}</dd></div>
            <div><dt>Duración</dt><dd>{medicamento.duracion}</dd></div>
          </dl>
        </li>)}
      </ol>
    </> : <div className="receta-vacia">
      <p>Esta consulta aún no tiene una receta.</p>
      <button className="boton boton-secundario" type="button" onClick={() => setEditando(true)}>
        <ClipboardPlus size={17} aria-hidden />Emitir receta
      </button>
    </div>}
    {editando && <EditorReceta api={api} consulta={consulta} cerrar={() => setEditando(false)}
      recuperar={() => { setEditando(false); recargar(v => v + 1) }}
      guardada={nueva => { setReceta(nueva); setEmitida(true); setEditando(false) }} />}
  </section>
}

type Fila = Medicamento & { filaId: number }
const nuevaFila = (filaId: number): Fila => ({ filaId, nombre: '', dosis: '', frecuencia: '', duracion: '' })
const campos = [
  { id: 'nombre', etiqueta: 'Medicamento', maximo: 160 },
  { id: 'dosis', etiqueta: 'Dosis', maximo: 120 },
  { id: 'frecuencia', etiqueta: 'Frecuencia', maximo: 120 },
  { id: 'duracion', etiqueta: 'Duración', maximo: 120 },
] as const

function EditorReceta({ api, consulta, cerrar, recuperar, guardada }: {
  api: PortalApi; consulta: Consulta; cerrar: () => void; recuperar: () => void; guardada: (receta: Receta) => void
}) {
  const [filas, setFilas] = useState(() => [nuevaFila(1)])
  const [siguiente, setSiguiente] = useState(2)
  const [ocupado, setOcupado] = useState(false)
  const [conflicto, setConflicto] = useState(false)
  const [error, setError] = useState('')

  async function emitir(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    if (ocupado || conflicto) return
    const medicamentos = filas.map(fila => ({
      nombre: fila.nombre.trim(), dosis: fila.dosis.trim(),
      frecuencia: fila.frecuencia.trim(), duracion: fila.duracion.trim(),
    }))
    if (medicamentos.some(item => Object.values(item).some(valor => !valor))) {
      setError('Completa los cuatro campos de cada medicamento.')
      return
    }
    setOcupado(true)
    setError('')
    try {
      guardada(await api.emitirReceta(consulta.pacienteId, consulta.id, medicamentos))
    } catch (err) {
      setError(mensaje(err))
      if (err instanceof ApiError && err.status === 409) setConflicto(true)
    } finally {
      setOcupado(false)
    }
  }

  return <Modal titulo="Emitir receta" cerrar={cerrar} ocupado={ocupado}>
    <form className="modal-cuerpo" onSubmit={emitir} autoComplete="off">
      <p className="muted">CITA-{consulta.citaId} · {consulta.motivo}</p>
      {filas.map((fila, index) => <fieldset className="receta-fila" key={fila.filaId} disabled={ocupado || conflicto}>
        <legend>Medicamento {index + 1}</legend>
        <div className="grid gap-3 sm:grid-cols-2">
          {campos.map(campo => <label className="campo" key={campo.id}>
            <span>{campo.etiqueta}</span>
            <input required value={fila[campo.id]} maxLength={campo.maximo}
              onChange={e => {
                const valor = e.target.value
                setFilas(actuales => actuales.map(item => item.filaId === fila.filaId ? { ...item, [campo.id]: valor } : item))
              }} />
          </label>)}
        </div>
        {filas.length > 1 && <button className="boton boton-enlace peligro-texto mt-2" type="button"
          aria-label={'Quitar medicamento ' + (index + 1)} onClick={() => setFilas(actuales => actuales.filter(item => item.filaId !== fila.filaId))}>
          <Trash2 size={15} aria-hidden />Quitar medicamento
        </button>}
      </fieldset>)}
      <div>
        <button type="button" className="boton boton-secundario" disabled={ocupado || conflicto || filas.length >= 20}
          onClick={() => { setFilas(actuales => [...actuales, nuevaFila(siguiente)]); setSiguiente(id => id + 1) }}>
          <Plus size={17} aria-hidden />Agregar medicamento
        </button>
      </div>
      {error && <Aviso>{error}</Aviso>}
      <div className="modal-acciones">
        <button type="button" className="boton boton-secundario" disabled={ocupado} onClick={cerrar}>Volver</button>
        {conflicto ? <button type="button" className="boton boton-primario" onClick={recuperar}>Ver receta emitida</button> :
          <button className="boton boton-primario" disabled={ocupado}>{ocupado ? 'Emitiendo…' : 'Guardar receta'}</button>}
      </div>
    </form>
  </Modal>
}
