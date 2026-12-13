import { useEffect, useState, type FormEvent } from 'react'
import { CircleDollarSign, Download, Receipt, Search } from 'lucide-react'
import { mensaje, type CitaCaja, type Comprobante, type MetodoPago, type PortalApi, type TipoComprobante } from './api'
import { Encabezado } from './Encabezado'
import { fechaCita, horaCita } from './time'
import { Aviso, Cargando, Modal } from './ui'

const moneda = new Intl.NumberFormat('es-PE', { style: 'currency', currency: 'PEN' })
const fechaPago = new Intl.DateTimeFormat('es-PE', { dateStyle: 'medium', timeStyle: 'short', timeZone: 'America/Lima' })
const metodos: Record<MetodoPago, string> = { EFECTIVO: 'Efectivo', TARJETA: 'Tarjeta', TRANSFERENCIA: 'Transferencia' }
const tipos: Record<TipoComprobante, string> = { BOLETA: 'Boleta', FACTURA: 'Factura' }
const estados: Record<CitaCaja['estado'], string> = {
  PROGRAMADA: 'Programada', ATENDIDA: 'Atendida', CANCELADA: 'Cancelada', NO_ASISTIO: 'No asistió',
}

export default function Caja({ api }: { api: PortalApi }) {
  const [vista, setVista] = useState<'cobros' | 'comprobantes'>('cobros')
  const [citaId, setCitaId] = useState('')
  const [comprobanteId, setComprobanteId] = useState<number | null>(null)
  const [revision, actualizar] = useState(0)
  return <>
    <Encabezado titulo="Caja" descripcion="Registra pagos de prueba y consulta sus comprobantes." />
    <div className="filtros farmacia-secciones" role="group" aria-label="Secciones de caja">
      <button type="button" aria-pressed={vista === 'cobros'} onClick={() => setVista('cobros')}>Cobros</button>
      <button type="button" aria-pressed={vista === 'comprobantes'} onClick={() => setVista('comprobantes')}>Comprobantes</button>
    </div>
    {vista === 'cobros'
      ? <Cobros api={api} citaId={citaId} seleccionar={setCitaId} verComprobante={setComprobanteId} revision={revision} />
      : <Historial api={api} verComprobante={setComprobanteId} revision={revision} />}
    {comprobanteId !== null && <VerComprobante id={comprobanteId} api={api} cerrar={() => setComprobanteId(null)}
      actualizada={() => actualizar(n => n + 1)} />}
  </>
}

function Cobros({ api, citaId, seleccionar, verComprobante, revision }: {
  api: PortalApi; citaId: string; seleccionar: (id: string) => void; verComprobante: (id: number) => void
  revision: number
}) {
  const [codigo, setCodigo] = useState(citaId ? 'CITA-' + citaId : '')
  const [datos, setDatos] = useState<{ cita: CitaCaja; comprobante: Comprobante | null } | null>(null)
  const [carga, setCarga] = useState({ pendiente: Boolean(citaId), error: '' })
  const [version, recargar] = useState(0)
  const [errorCodigo, setErrorCodigo] = useState('')
  const [noticia, setNoticia] = useState('')
  const [cobrando, setCobrando] = useState<CitaCaja | null>(null)

  useEffect(() => {
    if (!citaId) return
    const controller = new AbortController()
    setCarga({ pendiente: true, error: '' })
    api.citaCaja(citaId, controller.signal).then(resultado => {
      if (controller.signal.aborted) return
      setDatos(resultado)
      setCarga({ pendiente: false, error: '' })
    }).catch(error => {
      if (!controller.signal.aborted) setCarga({ pendiente: false, error: mensaje(error) })
    })
    return () => controller.abort()
  }, [api, citaId, version, revision])

  useEffect(() => { setNoticia('') }, [revision])

  function buscar(e: FormEvent) {
    e.preventDefault()
    const match = /^(?:CITA-)?([1-9][0-9]*)$/i.exec(codigo.trim())
    if (!match || !Number.isSafeInteger(Number(match[1]))) { setErrorCodigo('Ingresa un código como CITA-6.'); return }
    setErrorCodigo('')
    setNoticia('')
    setDatos(null)
    setCodigo('CITA-' + match[1])
    seleccionar(match[1])
    recargar(n => n + 1)
  }

  return <div className="space-y-5">
    <section className="tarjeta max-w-[720px]" aria-labelledby="buscar-cita">
      <div className="tarjeta-cabecera"><Search size={20} aria-hidden /><h2 id="buscar-cita">Buscar cita</h2></div>
      <form className="tarjeta-cuerpo busqueda-form" onSubmit={buscar}>
        <label className="campo flex-1"><span>Código de cita</span>
          <input required maxLength={24} placeholder="Ej. CITA-6" value={codigo}
            onChange={e => { setCodigo(e.target.value); setErrorCodigo('') }} />
        </label>
        <button className="boton boton-primario" disabled={carga.pendiente}><Search size={17} aria-hidden />Buscar cita</button>
      </form>
      {errorCodigo && <div className="tarjeta-mensaje"><Aviso>{errorCodigo}</Aviso></div>}
    </section>
    {noticia && <Aviso exito>{noticia}</Aviso>}
    {carga.pendiente ? <Cargando texto="Consultando cita…" /> : carga.error ? <Aviso>{carga.error}</Aviso> :
      datos && <DetalleCobro {...datos} cobrar={() => setCobrando(datos.cita)} verComprobante={verComprobante}
        actualizar={() => recargar(n => n + 1)} />}
    {cobrando && <EditorCobro api={api} cita={cobrando}
      cerrar={() => { setCobrando(null); recargar(n => n + 1) }}
      pagado={pago => {
        setCobrando(null)
        setNoticia('Pago registrado. Comprobante ' + pago.codigo + '.')
        recargar(n => n + 1)
        verComprobante(pago.id)
      }} />}
  </div>
}

function DetalleCobro({ cita, comprobante, cobrar, verComprobante, actualizar }: {
  cita: CitaCaja; comprobante: Comprobante | null; cobrar: () => void; verComprobante: (id: number) => void
  actualizar: () => void
}) {
  const bloqueada = cita.estado === 'CANCELADA' || cita.estado === 'NO_ASISTIO'
  const importe = comprobante?.importe ?? cita.tarifa
  return <section className="tarjeta" aria-labelledby="resultado-caja">
    <div className="tarjeta-cabecera"><CircleDollarSign size={20} aria-hidden /><h2 id="resultado-caja">CITA-{cita.id}</h2>
      <span className={'estado ml-auto ' + (comprobante ? 'estado-atendido' : bloqueada ? 'estado-cancelado' : 'estado-activo')}>
        {comprobante ? 'Pagada' : cita.compensacionPendiente ? 'Anulación en proceso' : bloqueada ? estados[cita.estado] : 'Pendiente de pago'}
      </span>
    </div>
    <dl className="caja-datos">
      <div><dt>Paciente</dt><dd>{cita.paciente}</dd><span>DNI {cita.dni}</span></div>
      <div><dt>Especialidad</dt><dd>{cita.especialidad}</dd><span>{fechaCita(cita.inicio)} · {horaCita(cita.inicio)}</span></div>
      <div><dt>Estado de la cita</dt><dd>{estados[cita.estado]}</dd></div>
    </dl>
    <div className="caja-total">
      <div><span>{comprobante ? 'Importe pagado' : 'Tarifa de la especialidad'}</span>
        <strong>{importe === null ? 'Tarifa pendiente' : moneda.format(importe)}</strong></div>
      {comprobante ? <button type="button" className="boton boton-secundario" onClick={() => verComprobante(comprobante.id)}>
        <Receipt size={18} aria-hidden />Ver comprobante
      </button> : cita.compensacionPendiente ? <button type="button" className="boton boton-secundario" onClick={actualizar}>
        Actualizar cita
      </button> : !bloqueada && importe !== null ? <button type="button" className="boton boton-primario" onClick={cobrar}>
        <CircleDollarSign size={18} aria-hidden />Registrar pago
      </button> : <p className="text-sm text-muted">{bloqueada ? 'Esta cita no admite pagos.' : 'Falta configurar la tarifa de esta especialidad.'}</p>}
    </div>
  </section>
}

function EditorCobro({ api, cita, cerrar, pagado }: {
  api: PortalApi; cita: CitaCaja; cerrar: () => void; pagado: (pago: Comprobante) => void
}) {
  const [metodo, setMetodo] = useState('')
  const [tipo, setTipo] = useState<TipoComprobante>('BOLETA')
  const [ocupado, setOcupado] = useState(false)
  const [error, setError] = useState('')

  async function confirmar(e: FormEvent) {
    e.preventDefault()
    if (ocupado || (metodo !== 'EFECTIVO' && metodo !== 'TARJETA' && metodo !== 'TRANSFERENCIA')) return
    setOcupado(true)
    setError('')
    try { pagado(await api.cobrarCita(cita, metodo, tipo)) }
    catch (err) { setError(mensaje(err)) }
    finally { setOcupado(false) }
  }

  return <Modal titulo="Registrar pago de prueba" cerrar={cerrar} ocupado={ocupado}>
    <form className="modal-cuerpo" onSubmit={confirmar}>
      <div className="caja-resumen">
        <span>CITA-{cita.id} · {cita.paciente}</span>
        <strong>{cita.tarifa === null ? '—' : moneda.format(cita.tarifa)}</strong>
      </div>
      <label className="campo"><span>Método de pago</span>
        <select value={metodo} onChange={e => setMetodo(e.target.value)} required disabled={ocupado}>
          <option value="" disabled>Selecciona un método</option>
          {Object.entries(metodos).map(([id, label]) => <option key={id} value={id}>{label}</option>)}
        </select>
      </label>
      <label className="campo"><span>Tipo de comprobante</span>
        <select value={tipo} onChange={e => setTipo(e.target.value === 'FACTURA' ? 'FACTURA' : 'BOLETA')} disabled={ocupado}>
          <option value="BOLETA">Boleta de demostración</option><option value="FACTURA">Factura de demostración</option>
        </select>
      </label>
      {error && <Aviso>{error}</Aviso>}
      <div className="modal-acciones">
        <button type="button" className="boton boton-secundario" disabled={ocupado} onClick={cerrar}>Volver</button>
        <button className="boton boton-primario" disabled={ocupado}>{ocupado ? 'Registrando…' : 'Confirmar pago'}</button>
      </div>
    </form>
  </Modal>
}

function Historial({ api, verComprobante, revision }: { api: PortalApi; verComprobante: (id: number) => void; revision: number }) {
  const [pagos, setPagos] = useState<Comprobante[] | null>(null)
  const [error, setError] = useState('')
  const [version, recargar] = useState(0)
  useEffect(() => {
    const controller = new AbortController()
    setError('')
    api.comprobantesCaja(controller.signal).then(pagos => {
      if (!controller.signal.aborted) setPagos(pagos)
    }).catch(err => {
      if (!controller.signal.aborted) setError(mensaje(err))
    })
    return () => controller.abort()
  }, [api, version, revision])

  return <section className="tarjeta" aria-labelledby="historial-caja">
    <div className="tarjeta-cabecera"><Receipt size={20} aria-hidden /><h2 id="historial-caja">Últimos comprobantes</h2></div>
    {error ? <div className="tarjeta-cuerpo space-y-3"><Aviso>{error}</Aviso>
      <button type="button" className="boton boton-secundario" onClick={() => recargar(n => n + 1)}>Volver a cargar</button>
    </div> : !pagos ? <Cargando texto="Consultando comprobantes…" /> :
      pagos.length === 0 ? <div className="vacio"><h3>Todavía no hay comprobantes registrados</h3></div> :
      <div className="tabla-scroll relative"><table className="tabla">
        <thead><tr><th scope="col">Código</th><th scope="col">Cita</th><th scope="col">Fecha</th><th scope="col">Importe</th>
          <th scope="col">Estado</th><th scope="col"><span className="sr-only">Acciones</span></th></tr></thead>
        <tbody>{pagos.map(pago => <tr key={pago.id}>
          <th scope="row">{pago.codigo}</th><td>CITA-{pago.citaId}</td>
          <td>{fechaPago.format(new Date(pago.registradoEn))}</td><td>{moneda.format(pago.importe)}</td>
          <td><EstadoComprobante pago={pago} /></td>
          <td><button type="button" className="boton boton-secundario" aria-label={'Ver comprobante ' + pago.codigo}
            onClick={() => verComprobante(pago.id)}>Ver comprobante</button></td>
        </tr>)}</tbody>
      </table></div>}
  </section>
}

function EstadoComprobante({ pago }: { pago: Comprobante }) {
  return pago.estado === 'ANULADO' ? <span className="estado estado-cancelado">Anulado</span>
    : <span className="estado estado-activo">Vigente</span>
}

function VerComprobante({ api, id, cerrar, actualizada }: {
  api: PortalApi; id: number; cerrar: () => void; actualizada: () => void
}) {
  const [pago, setPago] = useState<Comprobante | null>(null)
  const [error, setError] = useState('')
  const [confirmando, setConfirmando] = useState(false)
  const [motivo, setMotivo] = useState('')
  const [ocupado, setOcupado] = useState(false)
  const [errorAnulacion, setErrorAnulacion] = useState('')
  const [descargando, setDescargando] = useState(false)
  const [errorDescarga, setErrorDescarga] = useState('')
  useEffect(() => {
    const controller = new AbortController()
    api.comprobanteCaja(id, controller.signal)
      .then(pago => { if (!controller.signal.aborted) setPago(pago) })
      .catch(error => { if (!controller.signal.aborted) setError(mensaje(error)) })
    return () => controller.abort()
  }, [api, id])

  async function descargar(comprobante: Comprobante) {
    setDescargando(true)
    setErrorDescarga('')
    try {
      const enlace = document.createElement('a')
      const url = URL.createObjectURL(await api.descargarComprobante(comprobante.id))
      enlace.href = url
      enlace.download = comprobante.codigo + '.pdf'
      enlace.click()
      window.setTimeout(() => URL.revokeObjectURL(url), 1000)
    } catch (error) {
      setErrorDescarga(mensaje(error))
    } finally {
      setDescargando(false)
    }
  }

  async function anular(e: FormEvent) {
    e.preventDefault()
    if (ocupado || !motivo.trim()) return
    setErrorAnulacion('')
    setOcupado(true)
    try {
      setPago(await api.anularComprobante(id, motivo.trim()))
      setConfirmando(false)
      actualizada()
    } catch (err) {
      setErrorAnulacion(mensaje(err))
    } finally {
      setOcupado(false)
    }
  }

  return <Modal titulo="Comprobante de demostración" cerrar={cerrar} ocupado={ocupado}>
    <div className="modal-cuerpo">
      {error ? <Aviso>{error}</Aviso> : !pago ? <Cargando texto="Cargando comprobante…" /> :
        <>
          <div className="caja-resumen">
            <div><strong>{pago.codigo}</strong><span>{tipos[pago.tipo]} de prueba</span></div>
            <strong>{moneda.format(pago.importe)}</strong>
          </div>
          <div><EstadoComprobante pago={pago} /></div>
          <dl className="caja-datos comprobante-datos">
            <div><dt>Paciente</dt><dd>{pago.paciente}</dd><span>DNI {pago.dni}</span></div>
            <div><dt>Cita</dt><dd>CITA-{pago.citaId} · {pago.especialidad}</dd><span>{fechaCita(pago.inicioCita)} · {horaCita(pago.inicioCita)}</span></div>
            <div><dt>Método</dt><dd>{metodos[pago.metodo]}</dd></div>
            <div><dt>Registro</dt><dd>{fechaPago.format(new Date(pago.registradoEn))}</dd><span>Por {pago.usuario}</span></div>
          </dl>
          {pago.anuladoEn && <dl className="caja-datos comprobante-datos">
            <div><dt>Anulación</dt><dd>{fechaPago.format(new Date(pago.anuladoEn))}</dd><span>Por {pago.anuladoPor}</span></div>
            <div><dt>Motivo</dt><dd className="break-words">{pago.motivoAnulacion}</dd></div>
          </dl>}
        </>}
      {errorDescarga && <Aviso>{errorDescarga}</Aviso>}
      {confirmando ? <form className="space-y-3" onSubmit={anular}>
        <p className="text-sm text-muted">La cita volverá a quedar pendiente de pago.</p>
        <label className="campo"><span>Motivo de anulación</span>
          <textarea required maxLength={250} value={motivo} disabled={ocupado}
            onChange={e => { setMotivo(e.target.value); setErrorAnulacion('') }} autoFocus />
        </label>
        {errorAnulacion && <Aviso>{errorAnulacion}</Aviso>}
        <div className="modal-acciones">
          <button type="button" className="boton boton-secundario" disabled={ocupado}
            onClick={() => { setErrorAnulacion(''); setConfirmando(false) }}>Volver</button>
          <button className="boton boton-peligro" disabled={ocupado || !motivo.trim()}>
            {ocupado ? 'Anulando…' : 'Confirmar anulación'}
          </button>
        </div>
      </form> : <div className="modal-acciones">
        <button type="button" className="boton boton-secundario" onClick={cerrar}>Cerrar</button>
        {pago && <button type="button" className="boton boton-secundario" disabled={descargando} onClick={() => void descargar(pago)}>
          <Download size={16} aria-hidden /> {descargando ? 'Descargando…' : 'Descargar PDF'}
        </button>}
        {pago?.anulable && <button type="button" className="boton boton-peligro"
          onClick={() => setConfirmando(true)}>Anular comprobante</button>}
      </div>}
    </div>
  </Modal>
}
