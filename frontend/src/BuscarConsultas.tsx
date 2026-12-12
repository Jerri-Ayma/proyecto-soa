import { useEffect, useState, type FormEvent } from 'react'
import { Search } from 'lucide-react'
import { mensaje, type BusquedaConsultas, type FiltrosConsulta, type PortalApi, type ResultadoConsulta } from './api'
import { fechaHora } from './time'
import { Aviso, Cargando } from './ui'

type Solicitud = { filtros: FiltrosConsulta; pagina: number }

export function BuscarConsultas({ api, abrir }: { api: PortalApi; abrir: (resultado: ResultadoConsulta) => void }) {
  const [solicitud, setSolicitud] = useState<Solicitud | null>(null)
  const [respuesta, setRespuesta] = useState<BusquedaConsultas | null>(null)
  const [cargando, setCargando] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    if (!solicitud) return
    const controller = new AbortController()
    const { signal } = controller
    api.buscarConsultas(solicitud.filtros, solicitud.pagina, signal)
      .then(datos => { if (!signal.aborted) setRespuesta(datos) })
      .catch(err => { if (!signal.aborted) setError(mensaje(err)) })
      .finally(() => { if (!signal.aborted) setCargando(false) })
    return () => controller.abort()
  }, [api, solicitud])

  function cargar(filtros: FiltrosConsulta, pagina: number) {
    setError('')
    setCargando(true)
    setRespuesta(null)
    setSolicitud({ filtros, pagina })
  }

  function buscar(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    const form = new FormData(e.currentTarget)
    const dni = String(form.get('dni') ?? '').trim()
    const nombre = String(form.get('nombre') ?? '').trim()
    const fecha = String(form.get('fecha') ?? '')
    if (!dni && !nombre && !fecha) {
      setRespuesta(null)
      setError('Ingresa un DNI, nombre o fecha de consulta.')
      return
    }
    cargar({ dni, nombre, fecha }, 1)
  }

  return <section className="tarjeta" aria-labelledby="buscar-consultas">
    <div className="tarjeta-cabecera"><Search size={20} aria-hidden /><h2 id="buscar-consultas">Buscar consultas</h2></div>
    <form className="tarjeta-cuerpo space-y-4" onSubmit={buscar}>
      <p className="text-sm text-muted">Usa uno o varios filtros para buscar consultas registradas.</p>
      <fieldset disabled={cargando} className="grid items-end gap-3 sm:grid-cols-2 lg:grid-cols-[1fr_2fr_1fr_auto]">
        <label className="campo min-w-0"><span>DNI</span><input name="dni" inputMode="numeric" pattern="[0-9]{8}"
          maxLength={8} placeholder="Ej. 01234567" title="Ingresa ocho dígitos" /></label>
        <label className="campo min-w-0"><span>Nombre del paciente</span><input name="nombre" maxLength={201}
          placeholder="Nombres o apellidos" /></label>
        <label className="campo min-w-0"><span>Fecha de la consulta</span><input name="fecha" type="date" max="9999-12-31" /></label>
        <button className="boton boton-primario justify-center"><Search size={17} aria-hidden />Buscar consultas</button>
      </fieldset>
      {error && <Aviso>{error}</Aviso>}
    </form>
    {cargando && <Cargando texto="Buscando consultas…" />}
    {respuesta && solicitud && <>
      {respuesta.resultados.length > 0 ? <div className="tabla-scroll"><table className="tabla">
        <thead><tr>
          <th scope="col">Paciente</th><th scope="col">Cita</th><th scope="col">Fecha de la consulta</th>
          <th scope="col"><span className="sr-only">Acciones</span></th>
        </tr></thead>
        <tbody>{respuesta.resultados.map(fila => <tr key={fila.consultaId}>
          <th scope="row">
            {fila.nombres} {fila.apellidos}
            <small className="mt-0.5 block text-xs font-normal text-muted">DNI {fila.dni}</small>
          </th>
          <td>CITA-{fila.citaId}</td>
          <td>{fechaHora(fila.registradaEn)}</td>
          <td><button type="button" className="boton boton-secundario"
            aria-label={`Abrir consulta de CITA-${fila.citaId}`} onClick={() => abrir(fila)}>Abrir consulta</button></td>
        </tr>)}</tbody>
      </table></div> : <p className="tarjeta-cuerpo border-t border-linea text-sm text-muted" role="status">
        No se encontraron consultas con estos filtros.
      </p>}
      {(respuesta.pagina > 1 || respuesta.haySiguiente) && <nav aria-label="Páginas de consultas"
        className="tarjeta-cuerpo flex flex-wrap items-center justify-end gap-3 border-t border-linea">
        <span className="text-sm text-muted">Página {respuesta.pagina}</span>
        <button type="button" className="boton boton-secundario" disabled={respuesta.pagina === 1}
          onClick={() => cargar(solicitud.filtros, respuesta.pagina - 1)}>Anterior</button>
        <button type="button" className="boton boton-secundario" disabled={!respuesta.haySiguiente}
          onClick={() => cargar(solicitud.filtros, respuesta.pagina + 1)}>Siguiente</button>
      </nav>}
    </>}
  </section>
}
