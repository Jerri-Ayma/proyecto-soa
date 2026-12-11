import { useEffect, useState, type FormEvent } from 'react'
import { ClipboardList, PackageCheck, Pill, Search } from 'lucide-react'
import { mensaje, type Entrega, type PortalApi, type RecetaFarmacia } from './api'
import { Encabezado } from './Encabezado'
import Inventario from './Inventario'
import BandejaNotificaciones from './BandejaNotificaciones'
import { Aviso, Cargando } from './ui'

const formatoFecha = new Intl.DateTimeFormat('es-PE', {
  dateStyle: 'medium', timeStyle: 'short', timeZone: 'America/Lima',
})
const secciones = ['Recetas', 'Inventario', 'Dispensaciones', 'Avisos'] as const

export default function Farmacia({ api }: { api: PortalApi }) {
  const [seccion, setSeccion] = useState<typeof secciones[number]>('Recetas')
  const [recetaId, setRecetaId] = useState('')

  function verReceta(id: number) {
    setRecetaId(String(id))
    setSeccion('Recetas')
  }

  return <>
    <Encabezado titulo="Farmacia" descripcion="Consulta recetas, registra entregas y controla las existencias." />
    <div className="filtros farmacia-secciones" role="group" aria-label="Secciones de farmacia">
      {secciones.map(nombre => <button key={nombre} type="button" onClick={() => setSeccion(nombre)}
        aria-pressed={seccion === nombre}>{nombre}</button>)}
    </div>
    {seccion === 'Recetas' ? <Recetas api={api} recetaId={recetaId} seleccionar={setRecetaId} /> :
      seccion === 'Inventario' ? <Inventario api={api} /> :
      seccion === 'Dispensaciones' ? <Dispensaciones api={api} ver={verReceta} /> :
        <BandejaNotificaciones api={api} bandeja="farmacia" verReceta={verReceta} />}
  </>
}

function Recetas({ api, recetaId, seleccionar }: { api: PortalApi; recetaId: string; seleccionar: (id: string) => void }) {
  const [codigo, setCodigo] = useState(recetaId ? 'REC-' + recetaId : '')
  const [receta, setReceta] = useState<RecetaFarmacia | null>(null)
  const [carga, setCarga] = useState({ pendiente: Boolean(recetaId), error: '' })
  const [errorCodigo, setErrorCodigo] = useState('')
  const [revision, recargar] = useState(0)
  const [confirmacion, setConfirmacion] = useState('')

  useEffect(() => {
    if (!recetaId) return
    const controller = new AbortController()
    setCarga({ pendiente: true, error: '' })
    api.recetaFarmacia(recetaId, controller.signal).then(datos => {
      if (controller.signal.aborted) return
      setReceta(datos)
      setCarga({ pendiente: false, error: '' })
    }).catch(error => {
      if (!controller.signal.aborted) setCarga({ pendiente: false, error: mensaje(error) })
    })
    return () => controller.abort()
  }, [api, recetaId, revision])

  function buscar(e: FormEvent) {
    e.preventDefault()
    const match = /^(?:REC-)?([1-9][0-9]*)$/i.exec(codigo.trim())
    if (!match || !Number.isSafeInteger(Number(match[1]))) { setErrorCodigo('Ingresa un código como REC-1.'); return }
    setErrorCodigo('')
    setConfirmacion('')
    setReceta(null)
    setCodigo('REC-' + match[1])
    seleccionar(match[1])
    recargar(n => n + 1)
  }

  return <div className="space-y-5">
    <section className="tarjeta max-w-[720px]" aria-labelledby="buscar-receta">
      <div className="tarjeta-cabecera"><Search size={20} aria-hidden /><h2 id="buscar-receta">Buscar receta</h2></div>
      <form className="tarjeta-cuerpo busqueda-form" onSubmit={buscar}>
        <label className="campo flex-1">
          <span>Código de receta</span>
          <input required maxLength={24} placeholder="Ej. REC-1" value={codigo}
            onChange={e => { setCodigo(e.target.value); setErrorCodigo('') }} />
        </label>
        <button className="boton boton-primario" disabled={carga.pendiente}><Search size={17} aria-hidden />Buscar receta</button>
      </form>
      {errorCodigo && <div className="tarjeta-mensaje"><Aviso>{errorCodigo}</Aviso></div>}
    </section>
    {confirmacion && <Aviso exito>{confirmacion}</Aviso>}
    {carga.pendiente ? <Cargando texto="Consultando receta…" /> :
      carga.error ? <Aviso>{carga.error}</Aviso> :
      receta && <DetalleReceta key={receta.id} api={api} receta={receta} actualizar={() => recargar(n => n + 1)}
        dispensada={entrega => {
          setConfirmacion('Dispensación DIS-' + entrega.id + ' registrada. El stock fue actualizado.')
          recargar(n => n + 1)
        }} />}
  </div>
}

function DetalleReceta({ api, receta, actualizar, dispensada }: {
  api: PortalApi; receta: RecetaFarmacia; actualizar: () => void; dispensada: (entrega: Entrega) => void
}) {
  const [unidades, setUnidades] = useState<Record<number, string>>({})
  const [ocupado, setOcupado] = useState(false)
  const [error, setError] = useState('')
  const entrega = receta.entrega
  const sinExistencias = receta.medicamentos.some(item => !item.stock)

  async function dispensar(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    if (ocupado || entrega || sinExistencias) return
    setError('')
    setOcupado(true)
    try {
      const medicamentos = receta.medicamentos.map(item => ({
        posicion: item.posicion, cantidad: Number(unidades[item.posicion]),
      }))
      dispensada(await api.dispensar(receta.id, medicamentos))
    } catch (err) { setError(mensaje(err)) }
    finally { setOcupado(false) }
  }

  return <section className="tarjeta" aria-labelledby="receta-encontrada">
    <div className="tarjeta-cabecera flex-wrap"><Pill size={20} aria-hidden />
      <h2 id="receta-encontrada">REC-{receta.id}</h2>
      <span className={'estado ml-auto ' + (entrega ? 'estado-atendido' : 'estado-activo')}>
        {entrega ? 'Dispensada' : 'Pendiente'}
      </span>
    </div>
    <div className="tarjeta-cuerpo farmacia-identidad">
      <div><strong>{receta.paciente}</strong><span>DNI {receta.dni}</span></div>
      <div><strong>Prescrita por {receta.medico}</strong><span>{formatoFecha.format(new Date(receta.emitidaEn))}</span></div>
    </div>
    <form onSubmit={dispensar}>
      <ul className="farmacia-medicamentos">
        {receta.medicamentos.map(item => <li key={item.posicion}>
          <div>
            <h3>{item.nombre}</h3>
            <dl className="farmacia-indicaciones">
              <div><dt>Dosis</dt><dd>{item.dosis}</dd></div>
              <div><dt>Frecuencia</dt><dd>{item.frecuencia}</dd></div>
              <div><dt>Duración</dt><dd>{item.duracion}</dd></div>
            </dl>
          </div>
          <div className="farmacia-unidades">
            <span className="muted">{item.stock === null ? 'Sin registro en inventario' : 'Stock disponible: ' + item.stock}</span>
            {entrega ? <strong>Unidades entregadas: {item.entregadas}</strong> :
              <label className="campo"><span>Unidades a entregar</span>
                <input type="number" min={1} max={Math.min(item.stock || 1, 9999)} step={1} required disabled={ocupado || !item.stock}
                  aria-label={'Unidades a entregar de ' + item.nombre + ' (renglón ' + item.posicion + ')'}
                  value={unidades[item.posicion] ?? ''}
                  onChange={e => setUnidades(prev => ({ ...prev, [item.posicion]: e.target.value }))} />
              </label>}
          </div>
        </li>)}
      </ul>
      <div className="farmacia-pie">
        {entrega ? <p><strong>DIS-{entrega.id}</strong> · Entregada por {entrega.usuario} · {formatoFecha.format(new Date(entrega.entregadaEn))}</p> :
          <>
            {sinExistencias && <p>Registra existencias para todos los medicamentos en <strong>Inventario</strong> antes de confirmar.</p>}
            {error && <Aviso>{error}</Aviso>}
            <div className="flex flex-wrap justify-end gap-2.5">
              <button type="button" className="boton boton-secundario" disabled={ocupado} onClick={actualizar}>Actualizar stock</button>
              <button className="boton boton-primario" disabled={ocupado || sinExistencias}>
                <PackageCheck size={18} aria-hidden />{ocupado ? 'Registrando…' : 'Confirmar dispensación'}
              </button>
            </div>
          </>}
      </div>
    </form>
  </section>
}

function Dispensaciones({ api, ver }: { api: PortalApi; ver: (id: number) => void }) {
  const [entregas, setEntregas] = useState<Entrega[] | null>(null)
  const [error, setError] = useState('')
  const [version, recargar] = useState(0)

  useEffect(() => {
    const controller = new AbortController()
    setError('')
    api.dispensaciones(controller.signal).then(datos => {
      if (!controller.signal.aborted) setEntregas(datos)
    }).catch(e => {
      if (!controller.signal.aborted) setError(mensaje(e))
    })
    return () => controller.abort()
  }, [api, version])

  return <section className="tarjeta" aria-labelledby="dispensaciones">
    <div className="tarjeta-cabecera"><ClipboardList size={20} aria-hidden /><h2 id="dispensaciones">Últimas dispensaciones</h2></div>
    {error ? <div className="tarjeta-cuerpo space-y-3"><Aviso>{error}</Aviso>
      <button type="button" className="boton boton-secundario" onClick={() => recargar(n => n + 1)}>Volver a cargar</button>
    </div> : !entregas ? <Cargando texto="Consultando entregas…" /> :
      entregas.length === 0 ? <div className="vacio"><h3>Todavía no hay dispensaciones registradas</h3></div> :
      <div className="tabla-scroll"><table className="tabla">
        <thead><tr><th scope="col">Dispensación</th><th scope="col">Receta</th><th scope="col">Fecha y hora</th><th scope="col">Usuario</th></tr></thead>
        <tbody>{entregas.map(item => <tr key={item.id}>
          <th scope="row">DIS-{item.id}</th>
          <td><button type="button" className="boton boton-enlace" aria-label={'Ver receta REC-' + item.recetaId}
            onClick={() => ver(item.recetaId)}>REC-{item.recetaId}</button></td>
          <td>{formatoFecha.format(new Date(item.entregadaEn))}</td><td>{item.usuario}</td>
        </tr>)}</tbody>
      </table></div>}
  </section>
}
