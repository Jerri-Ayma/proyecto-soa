import { useEffect, useState, type FormEvent } from 'react'
import { Boxes, Plus } from 'lucide-react'
import { mensaje, type PortalApi, type Producto } from './api'
import { Aviso, Cargando, Modal } from './ui'

export default function Inventario({ api }: { api: PortalApi }) {
  const [productos, setProductos] = useState<Producto[] | null>(null)
  const [error, setError] = useState('')
  const [version, recargar] = useState(0)
  const [edicion, setEdicion] = useState<Producto | 'nuevo' | null>(null)
  const [noticia, setNoticia] = useState('')

  useEffect(() => {
    const controller = new AbortController()
    setError('')
    api.inventario(controller.signal).then(datos => {
      if (!controller.signal.aborted) setProductos(datos)
    }).catch(e => {
      if (!controller.signal.aborted) setError(mensaje(e))
    })
    return () => controller.abort()
  }, [api, version])

  return <>
    {noticia && <div className="mb-5"><Aviso exito>{noticia}</Aviso></div>}
    <section className="tarjeta" aria-labelledby="inventario-titulo">
      <div className="farmacia-inventario-cabecera">
        <div className="tarjeta-cabecera"><Boxes size={20} aria-hidden /><h2 id="inventario-titulo">Existencias de farmacia</h2></div>
        <button type="button" className="boton boton-primario" onClick={() => setEdicion('nuevo')}>
          <Plus size={18} aria-hidden />Nuevo medicamento
        </button>
      </div>
      {error ? <div className="tarjeta-cuerpo space-y-3"><Aviso>{error}</Aviso>
        <button type="button" className="boton boton-secundario" onClick={() => recargar(n => n + 1)}>Volver a cargar</button>
      </div> : !productos ? <Cargando texto="Consultando inventario…" /> :
        productos.length === 0 ? <div className="vacio"><h3>Todavía no hay medicamentos en inventario</h3></div> :
        <div className="tabla-scroll"><table className="tabla">
          <thead><tr><th scope="col">Medicamento</th><th scope="col">Unidades disponibles</th>
            <th scope="col"><span className="sr-only">Acciones</span></th></tr></thead>
          <tbody>{productos.map(producto => <tr key={producto.id}>
            <th scope="row">{producto.nombre}</th><td>{producto.stock}</td>
            <td><div className="acciones-tabla"><button type="button" className="boton boton-secundario" onClick={() => setEdicion(producto)}
              aria-label={'Registrar entrada de ' + producto.nombre}>Registrar entrada</button></div></td>
          </tr>)}</tbody>
        </table></div>}
    </section>
    {edicion && <EditorInventario api={api} producto={edicion === 'nuevo' ? undefined : edicion}
      cerrar={() => setEdicion(null)} guardado={producto => {
        setNoticia(producto.nombre + ': ' + producto.stock + ' unidades disponibles.')
        setEdicion(null)
        recargar(n => n + 1)
      }} />}
  </>
}

function EditorInventario({ api, producto, cerrar, guardado }: {
  api: PortalApi; producto?: Producto; cerrar: () => void; guardado: (producto: Producto) => void
}) {
  const [ocupado, setOcupado] = useState(false)
  const [error, setError] = useState('')

  async function guardar(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    if (ocupado) return
    const form = new FormData(e.currentTarget)
    const nombre = String(form.get('nombre') ?? '').trim()
    if (!producto && !nombre) { setError('Ingresa el nombre del medicamento.'); return }
    const cantidad = Number(form.get('cantidad'))
    setOcupado(true)
    setError('')
    try {
      guardado(producto ? await api.ingresarStock(producto.id, cantidad) : await api.crearProducto(nombre, cantidad))
    } catch (err) { setError(mensaje(err)) }
    finally { setOcupado(false) }
  }

  return <Modal titulo={producto ? 'Registrar entrada' : 'Nuevo medicamento'} cerrar={cerrar} ocupado={ocupado}>
    <form className="modal-cuerpo" onSubmit={guardar}>
      {producto ? <p className="muted">{producto.nombre} · Stock actual: {producto.stock} unidades</p> :
        <label className="campo"><span>Nombre del medicamento</span><input name="nombre" autoFocus required maxLength={160} />
          <small>Usa el nombre que figura en la receta.</small></label>}
      <label className="campo"><span>{producto ? 'Unidades que ingresan' : 'Stock inicial'}</span>
        <input name="cantidad" type="number" required min={producto ? 1 : 0} max={1000000} step={1}
          defaultValue={producto ? undefined : 0} autoFocus={Boolean(producto)} />
      </label>
      {error && <Aviso>{error}</Aviso>}
      <div className="modal-acciones">
        <button type="button" className="boton boton-secundario" onClick={cerrar} disabled={ocupado}>Volver</button>
        <button className="boton boton-primario" disabled={ocupado}>{ocupado ? 'Guardando…' : producto ? 'Guardar entrada' : 'Guardar medicamento'}</button>
      </div>
    </form>
  </Modal>
}
