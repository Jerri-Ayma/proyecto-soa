import { useEffect, useState } from 'react'
import { Bell, Mail, RefreshCw } from 'lucide-react'
import { mensaje, type MensajeBandeja, type PortalApi } from './api'
import { Aviso, Cargando } from './ui'

const fecha = new Intl.DateTimeFormat('es-PE', {
  dateStyle: 'medium', timeStyle: 'short', timeZone: 'America/Lima',
})

type Resultado = { mensajes: MensajeBandeja[] } | { error: string }

export default function BandejaNotificaciones({ api, bandeja, verReceta }: {
  api: PortalApi; bandeja: 'correos' | 'farmacia'; verReceta?: (id: number) => void
}) {
  const [resultado, setResultado] = useState<Resultado | null>(null)
  const [revision, actualizar] = useState(0)
  const correo = bandeja === 'correos'
  const Icono = correo ? Mail : Bell

  useEffect(() => {
    const controller = new AbortController()
    api.notificaciones(bandeja, controller.signal).then(mensajes => {
      if (!controller.signal.aborted) setResultado({ mensajes })
    }).catch(error => {
      if (!controller.signal.aborted) setResultado({ error: mensaje(error) })
    })
    return () => controller.abort()
  }, [api, bandeja, revision])

  return <section className="tarjeta" aria-labelledby="bandeja-notificaciones">
    <div className="tarjeta-cabecera bandeja-cabecera">
      <Icono size={20} aria-hidden />
      <h2 id="bandeja-notificaciones">{correo ? 'Últimos correos' : 'Avisos de recetas'}</h2>
      <button type="button" className="boton boton-secundario" disabled={!resultado}
        onClick={() => { setResultado(null); actualizar(n => n + 1) }}>
        <RefreshCw size={16} aria-hidden />Actualizar
      </button>
    </div>
    {!resultado ? <Cargando texto="Consultando mensajes…" /> :
      'error' in resultado ? <div className="tarjeta-cuerpo"><Aviso>{resultado.error}</Aviso></div> :
      resultado.mensajes.length === 0 ? <div className="vacio"><h3>Todavía no hay mensajes</h3></div> :
        <ul className="bandeja-lista">
          {resultado.mensajes.map(item => <li key={item.id} className="bandeja-fila">
            <div className="bandeja-mensaje">
              <h3>{item.asunto}</h3>
              {correo && <p className="bandeja-destinatario">Para {item.destinatario}</p>}
              <p className="bandeja-texto">{item.contenido}</p>
            </div>
            <div className="bandeja-meta">
              <time dateTime={item.publicadoEn}>{fecha.format(new Date(item.publicadoEn))}</time>
              {correo && item.tokenEncuesta && <a className="boton boton-secundario"
                href={'/encuesta#' + encodeURIComponent(item.tokenEncuesta)} target="_blank" rel="noreferrer">
                Responder encuesta
              </a>}
              {verReceta && <button type="button" className="boton boton-secundario"
                onClick={() => verReceta(item.referenciaId)}>Ver receta REC-{item.referenciaId}</button>}
            </div>
          </li>)}
        </ul>}
  </section>
}
