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
    <div className="tarjeta-cabecera flex-wrap">
      <Icono size={20} aria-hidden />
      <h2 id="bandeja-notificaciones">{correo ? 'Últimos correos' : 'Avisos de recetas'}</h2>
      <button type="button" className="boton boton-secundario ml-auto" disabled={!resultado}
        onClick={() => { setResultado(null); actualizar(n => n + 1) }}>
        <RefreshCw size={16} aria-hidden />Actualizar
      </button>
    </div>
    {!resultado ? <Cargando texto="Consultando mensajes…" /> :
      'error' in resultado ? <div className="tarjeta-cuerpo"><Aviso>{resultado.error}</Aviso></div> :
      resultado.mensajes.length === 0 ? <div className="vacio"><h3>Todavía no hay mensajes</h3></div> :
        <ul>
          {resultado.mensajes.map(item => <li key={item.id} className="tarjeta-cuerpo border-t border-linea">
            <div className="flex flex-wrap items-baseline justify-between gap-2">
              <h3 className="font-semibold">{item.asunto}</h3>
              <time className="text-sm text-muted" dateTime={item.publicadoEn}>{fecha.format(new Date(item.publicadoEn))}</time>
            </div>
            {correo && <p className="mt-1 text-sm text-muted break-all">Para {item.destinatario}</p>}
            <p className="mt-3 whitespace-pre-wrap wrap-break-word text-sm">{item.contenido}</p>
            {verReceta && <button type="button" className="boton boton-secundario mt-3"
              onClick={() => verReceta(item.referenciaId)}>Ver receta REC-{item.referenciaId}</button>}
          </li>)}
        </ul>}
  </section>
}
