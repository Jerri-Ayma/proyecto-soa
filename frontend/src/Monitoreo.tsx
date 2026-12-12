import { useEffect, useState } from 'react'
import { Activity, RefreshCw, ShieldAlert } from 'lucide-react'
import { mensaje, type MonitoreoGateway, type PortalApi } from './api'
import { Encabezado } from './Encabezado'
import { Aviso, Cargando } from './ui'

const fechaHora = new Intl.DateTimeFormat('es-PE', { timeZone: 'America/Lima', timeStyle: 'medium' })
const numero = new Intl.NumberFormat('es-PE', { maximumFractionDigits: 1 })
const estados = {
  DISPONIBLE: { texto: 'Responde', estilo: 'estado-activo' },
  DEGRADADO: { texto: 'Respuesta inesperada', estilo: 'estado-cancelado' },
  SIN_RESPUESTA: { texto: 'Sin respuesta', estilo: 'estado-cancelado' },
  PENDIENTE: { texto: 'Por comprobar', estilo: 'estado-atendido' },
}

const ms = (valor: number | null) => valor === null ? '—' : numero.format(valor) + ' ms'
const hora = (valor: string | null) => valor ? fechaHora.format(new Date(valor)) : '—'

export default function Monitoreo({ api }: { api: PortalApi }) {
  const [resultado, setResultado] = useState<MonitoreoGateway | { error: string } | null>(null)
  const [revision, actualizar] = useState(0)

  useEffect(() => {
    const controller = new AbortController()
    let temporizador: number | undefined
    async function consultar() {
      try {
        const datos = await api.monitoreo(controller.signal)
        if (!controller.signal.aborted) setResultado(datos)
      } catch (err) {
        if (!controller.signal.aborted) setResultado({ error: mensaje(err) })
      } finally {
        if (!controller.signal.aborted) temporizador = window.setTimeout(consultar, 5000)
      }
    }
    void consultar()
    return () => {
      controller.abort()
      window.clearTimeout(temporizador)
    }
  }, [api, revision])

  return <>
    <Encabezado titulo="Monitoreo" descripcion="Revisa la respuesta de los servicios y el tráfico del Gateway."
      accion={<button type="button" className="boton boton-secundario" onClick={() => actualizar(v => v + 1)} disabled={!resultado}>
        <RefreshCw size={16} aria-hidden />Actualizar
      </button>} />
    {!resultado ? <Cargando texto="Consultando el estado de los servicios…" /> :
      'error' in resultado ? <Aviso>{resultado.error}</Aviso> : <Resumen datos={resultado} />}
  </>
}

function Resumen({ datos }: { datos: MonitoreoGateway }) {
  const { alerta, trafico } = datos
  const indicadores = [
    { nombre: 'Solicitudes', valor: numero.format(trafico.solicitudes) },
    { nombre: 'Latencia media', valor: ms(trafico.mediaMs) },
    { nombre: 'Errores 4xx', valor: numero.format(trafico.erroresCliente) },
    { nombre: 'Errores 5xx', valor: numero.format(trafico.erroresServidor) },
  ]
  return <div className="space-y-5">
    <p className="text-sm text-muted">Últimos {datos.ventanaSegundos / 60} minutos · Actualizado a las {hora(datos.fecha)}</p>
    <dl className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
      {indicadores.map(i => <div key={i.nombre} className="tarjeta p-5">
        <dt className="text-sm font-medium text-muted">{i.nombre}</dt>
        <dd className="mt-1 font-display text-2xl font-extrabold tabular-nums">{i.valor}</dd>
        {i.nombre === 'Latencia media' && <dd className="mt-1 text-xs text-muted">Máxima {ms(trafico.maxMs)}</dd>}
      </div>)}
    </dl>
    <section className="tarjeta" aria-labelledby="servicios-monitoreo">
      <div className="tarjeta-cabecera"><Activity size={20} aria-hidden /><h2 id="servicios-monitoreo">Servicios</h2></div>
      <div className="tabla-scroll" tabIndex={0} role="region" aria-labelledby="servicios-monitoreo">
        <table className="tabla">
          <thead><tr>
            <th scope="col">Servicio</th><th scope="col">Estado HTTP</th><th scope="col">Comprobado a las</th>
            <th scope="col">Solicitudes</th><th scope="col">Latencia media</th><th scope="col">Errores 5xx</th>
          </tr></thead>
          <tbody>{datos.servicios.map(({ nombre, sonda, trafico: grupo }) => {
            const estado = estados[sonda.estado]
            return <tr key={nombre}>
              <th scope="row">{nombre}</th>
              <td><span className={'estado ' + estado.estilo}>{estado.texto}</span>
                {sonda.codigoHttp !== null && <small>HTTP {sonda.codigoHttp} · {ms(sonda.latenciaMs)}</small>}
              </td>
              <td>{hora(sonda.comprobadaEn)}</td><td>{numero.format(grupo.solicitudes)}</td>
              <td>{ms(grupo.mediaMs)}</td><td>{numero.format(grupo.erroresServidor)}</td>
            </tr>
          })}</tbody>
        </table>
      </div>
    </section>
    <section className="tarjeta" aria-labelledby="rechazos-monitoreo">
      <div className="tarjeta-cabecera"><ShieldAlert size={20} aria-hidden /><h2 id="rechazos-monitoreo">Accesos rechazados</h2></div>
      <div className="tarjeta-cuerpo space-y-3">
        {alerta.activa && <Aviso>Alerta de demostración. Se alcanzó el umbral de accesos rechazados.</Aviso>}
        <p className="text-sm text-muted">
          {alerta.rechazos} en los últimos {alerta.ventanaSegundos} segundos. Umbral de alerta {alerta.umbral}.
        </p>
        {!datos.rechazos.length && <p className="text-sm text-muted">Sin rechazos recientes.</p>}
      </div>
      {datos.rechazos.length > 0 && <div className="tabla-scroll">
        <table className="tabla">
          <thead><tr><th scope="col">Hora</th><th scope="col">Servicio</th><th scope="col">Respuesta</th></tr></thead>
          <tbody>{datos.rechazos.map((r, i) => <tr key={r.fecha + i}>
            <td>{hora(r.fecha)}</td><td>{r.servicio}</td><td>HTTP {r.codigoHttp}</td>
          </tr>)}</tbody>
        </table>
      </div>}
    </section>
  </div>
}
