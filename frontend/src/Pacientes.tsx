import { useEffect, useState, type FormEvent } from 'react'
import { ArrowRight, CalendarPlus, ContactRound, IdCard, Mail, MapPin, Pencil, Phone, Search, UserMinus, UserPlus, UserRound } from 'lucide-react'
import { ApiError, mensaje, type BajaPaciente, type DatosPaciente, type Paciente, type PaginaPacientes, type PortalApi } from './api'
import { Aviso, Modal } from './ui'
import { Encabezado } from './Encabezado'

const dniValido = /^[0-9]{8}$/

export function Pacientes({ api, paciente, seleccionar, irCitas, administrar = false }: {
  api: PortalApi; paciente: Paciente | null; seleccionar: (paciente: Paciente | null) => void
  irCitas: (reservar: boolean) => void; administrar?: boolean
}) {
  const [accion, setAccion] = useState<'editar' | 'baja' | null>(null)
  const [aviso, setAviso] = useState('')
  const [revision, setRevision] = useState(0)

  return <>
    <Encabezado titulo="Pacientes" descripcion={administrar
      ? 'Consulta el padrón y tramita la baja de fichas.'
      : 'Busca por DNI para consultar, actualizar o registrar una ficha.'} />
    {aviso && <div className="mb-5"><Aviso exito>{aviso}</Aviso></div>}
    <div className="pacientes-grid">
      <BuscarPaciente api={api} paciente={paciente} permitirRegistro={!administrar} seleccionar={dato => { setAviso(''); seleccionar(dato) }} />
      <section className="tarjeta ficha" aria-labelledby="titulo-ficha">
        <div className="tarjeta-cabecera"><ContactRound size={20} aria-hidden /><h2 id="titulo-ficha">Ficha del paciente</h2></div>
        {paciente ? <div className="ficha-contenido">
          <div className="ficha-identidad">
            <span className="ficha-avatar" aria-hidden>{(paciente.nombres[0] + paciente.apellidos[0]).toUpperCase()}</span>
            <div>
              <h3>{paciente.nombres} {paciente.apellidos}</h3>
              <span>DNI {paciente.dni} · Ficha PAC-{paciente.id}</span>
            </div>
            <span className={'estado ml-auto ' + (paciente.activo ? 'estado-activo' : 'estado-cancelado')}>
              {paciente.activo ? 'Activa' : 'Inactiva'}
            </span>
          </div>
          <dl className="ficha-datos">
            <div><dt><Phone size={16} aria-hidden />Teléfono</dt><dd>{paciente.telefono || '—'}</dd></div>
            <div><dt><Mail size={16} aria-hidden />Correo</dt><dd>{paciente.correo || '—'}</dd></div>
            <div><dt><MapPin size={16} aria-hidden />Dirección</dt><dd>{paciente.direccion || '—'}</dd></div>
          </dl>
          <div className="ficha-acciones">
            {!administrar && paciente.activo && <button type="button" className="boton boton-primario" onClick={() => irCitas(true)}>
              <CalendarPlus size={17} aria-hidden />Reservar cita
            </button>}
            {!administrar && <>
              <button type="button" className="boton boton-secundario" onClick={() => irCitas(false)}>
                Ver citas <ArrowRight size={17} aria-hidden />
              </button>
              <button type="button" className="boton boton-secundario" onClick={() => setAccion('editar')}>
                <Pencil size={16} aria-hidden />Editar ficha
              </button>
            </>}
            {(administrar || paciente.activo) && <button type="button" className="boton boton-enlace peligro-texto" onClick={() => setAccion('baja')}>
              <UserMinus size={16} aria-hidden />Dar de baja
            </button>}
          </div>
        </div> : <div className="vacio ficha-vacia">
          <div className="vacio-icono"><UserRound size={29} strokeWidth={1.6} aria-hidden /></div>
          <h3>Sin paciente seleccionado</h3>
          <p>La ficha aparecerá aquí después de la búsqueda.</p>
        </div>}
      </section>
    </div>
    {paciente && accion === 'editar' && <EditorPaciente api={api} paciente={paciente}
      cerrar={() => setAccion(null)} guardado={actualizado => {
        seleccionar(actualizado)
        setAccion(null)
        setAviso('Ficha actualizada.')
      }} />}
    {administrar && <PadronPacientes api={api} revision={revision} seleccionar={seleccionar} />}
    {paciente && accion === 'baja' && <ConfirmarBaja api={api} paciente={paciente} eliminar={administrar} cerrar={() => setAccion(null)}
      resuelta={baja => {
        seleccionar(baja.paciente)
        setRevision(actual => actual + 1)
        setAccion(null)
        setAviso(baja.accion === 'ELIMINADO' ? 'Ficha eliminada.' : 'Ficha desactivada. Las citas y la historia clínica se conservan.')
      }} />}
  </>
}

export function BuscarPaciente({ api, paciente, seleccionar, permitirRegistro = true }: {
  api: PortalApi; paciente: Paciente | null; seleccionar: (paciente: Paciente | null) => void; permitirRegistro?: boolean
}) {
  const [dni, setDni] = useState(paciente?.dni ?? '')
  const [buscando, setBuscando] = useState(false)
  const [ausente, setAusente] = useState('')
  const [error, setError] = useState('')
  const [registro, setRegistro] = useState<string | null>(null)
  const dniSeleccionado = paciente?.dni

  useEffect(() => {
    if (dniSeleccionado) setDni(dniSeleccionado)
  }, [dniSeleccionado])

  async function buscar(e: FormEvent) {
    e.preventDefault()
    if (buscando) return
    if (!dniValido.test(dni)) { setError('Ingresa un DNI de ocho dígitos.'); return }
    setError('')
    setAusente('')
    setBuscando(true)
    seleccionar(null)
    try { seleccionar(await api.buscarPaciente(dni)) }
    catch (err) {
      if (permitirRegistro && err instanceof ApiError && err.status === 404) setAusente(dni)
      else setError(mensaje(err))
    } finally { setBuscando(false) }
  }

  return <section className="tarjeta busqueda">
    <div className="tarjeta-cabecera"><Search size={20} aria-hidden /><h2>Buscar paciente</h2></div>
    <form className="tarjeta-cuerpo busqueda-form" onSubmit={buscar}>
      <label className="campo flex-1">
        <span>DNI del paciente</span>
        <span className="input-icono"><IdCard size={18} aria-hidden />
          <input value={dni} onChange={e => { setDni(e.target.value.replace(/[^0-9]/g, '')); setAusente(''); setError('') }}
            inputMode="numeric" maxLength={8} pattern="[0-9]{8}" required placeholder="Ej. 01234567" disabled={buscando} />
        </span>
      </label>
      <button className="boton boton-primario" disabled={buscando}><Search size={17} aria-hidden />{buscando ? 'Buscando…' : 'Buscar'}</button>
    </form>
    {error && <div className="tarjeta-mensaje"><Aviso>{error}</Aviso></div>}
    {ausente ? <div className="busqueda-resultado">
      <div><strong>No encontramos ese DNI</strong><p>Registra al paciente para agendar su primera cita.</p></div>
      <button type="button" className="boton boton-secundario" onClick={() => setRegistro(ausente)}><UserPlus size={17} aria-hidden />Registrar paciente</button>
    </div> : permitirRegistro && <div className="busqueda-pie">
      <span>¿El paciente aún no tiene ficha?</span>
      <button type="button" className="boton boton-enlace" disabled={buscando} onClick={() => setRegistro(dni)}>
        <UserPlus size={17} aria-hidden />Registrar paciente
      </button>
    </div>}
    {registro !== null && <EditorPaciente api={api} dni={registro} cerrar={() => setRegistro(null)} guardado={nuevo => {
      setDni(nuevo.dni); setAusente(''); setError(''); setRegistro(null); seleccionar(nuevo)
    }} />}
  </section>
}

function EditorPaciente({ api, dni = '', paciente, cerrar, guardado }: {
  api: PortalApi; dni?: string; paciente?: Paciente; cerrar: () => void; guardado: (paciente: Paciente) => void
}) {
  const [ocupado, setOcupado] = useState(false)
  const [error, setError] = useState('')
  async function guardar(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    if (ocupado) return
    const form = new FormData(e.currentTarget)
    const texto = (campo: string) => String(form.get(campo) || '').trim()
    const datos: DatosPaciente = {
      dni: texto('dni'), nombres: texto('nombres'), apellidos: texto('apellidos'),
      telefono: texto('telefono') || null, correo: texto('correo') || null, direccion: texto('direccion') || null,
    }
    if (!datos.nombres || !datos.apellidos) { setError('Ingresa los nombres y apellidos del paciente.'); return }
    setOcupado(true)
    setError('')
    try { guardado(await (paciente ? api.editarPaciente(paciente.id, datos) : api.crearPaciente(datos))) }
    catch (err) { setError(mensaje(err)) }
    finally { setOcupado(false) }
  }
  return <Modal titulo={paciente ? 'Editar ficha' : 'Registrar paciente'} cerrar={cerrar} ocupado={ocupado}>
    <form className="modal-cuerpo" onSubmit={guardar}>
      <label className="campo"><span>DNI</span><input name="dni" defaultValue={paciente?.dni ?? dni} inputMode="numeric" pattern="[0-9]{8}"
        maxLength={8} required placeholder="Ocho dígitos" autoFocus /></label>
      <div className="grid gap-4 sm:grid-cols-2">
        <label className="campo"><span>Nombres</span><input name="nombres" defaultValue={paciente?.nombres} required maxLength={100} /></label>
        <label className="campo"><span>Apellidos</span><input name="apellidos" defaultValue={paciente?.apellidos} required maxLength={100} /></label>
        <label className="campo"><span>Teléfono <small>(opcional)</small></span><input name="telefono" defaultValue={paciente?.telefono ?? ''} type="tel" maxLength={25} /></label>
        <label className="campo"><span>Correo <small>(opcional)</small></span><input name="correo" defaultValue={paciente?.correo ?? ''} type="email" maxLength={254} /></label>
      </div>
      <label className="campo"><span>Dirección <small>(opcional)</small></span><input name="direccion" defaultValue={paciente?.direccion ?? ''} maxLength={200} /></label>
      {error && <Aviso>{error}</Aviso>}
      <div className="modal-acciones">
        <button type="button" className="boton boton-secundario" disabled={ocupado} onClick={cerrar}>Volver</button>
        <button className="boton boton-primario" disabled={ocupado}>{ocupado ? 'Guardando…' : paciente ? 'Guardar cambios' : 'Guardar paciente'}</button>
      </div>
    </form>
  </Modal>
}

function PadronPacientes({ api, revision, seleccionar }: {
  api: PortalApi; revision: number; seleccionar: (paciente: Paciente) => void
}) {
  const [pagina, setPagina] = useState(0)
  const [datos, setDatos] = useState<PaginaPacientes | null>(null)
  const [error, setError] = useState('')
  useEffect(() => {
    const controller = new AbortController()
    api.listarPacientes(pagina, controller.signal).then(padron => {
      if (controller.signal.aborted) return
      if (!padron.resultados.length && pagina > 0) { setPagina(pagina - 1); return }
      setError('')
      setDatos(padron)
    }).catch(error => {
      if (!controller.signal.aborted) { setDatos(null); setError(mensaje(error)) }
    })
    return () => controller.abort()
  }, [api, pagina, revision])

  return <section className="tarjeta mt-5" aria-labelledby="titulo-padron">
    <div className="tarjeta-cabecera"><ContactRound size={20} aria-hidden /><h2 id="titulo-padron">Padrón de pacientes</h2></div>
    {error ? <div className="p-5"><Aviso>{error}</Aviso></div> : !datos || datos.pagina !== pagina
      ? <p className="p-5" role="status">Cargando pacientes…</p>
      : <div className="p-5">
        <ul className="divide-y divide-linea">
          {datos.resultados.map(paciente => <li key={paciente.id} className="flex flex-wrap items-center justify-between gap-2 py-2">
            <div><strong>{paciente.nombres} {paciente.apellidos}</strong><span className="ml-2 text-sm text-muted">DNI {paciente.dni}</span></div>
            <button type="button" className="boton boton-secundario" onClick={() => seleccionar(paciente)}>Abrir ficha</button>
          </li>)}
        </ul>
        <div className="mt-3 flex flex-wrap items-center justify-between gap-2">
          <span className="text-sm text-muted">Página {pagina + 1} · {datos.total} fichas</span>
          <div className="flex gap-2">
            <button type="button" className="boton boton-secundario" disabled={pagina === 0} onClick={() => setPagina(pagina - 1)}>Anterior</button>
            <button type="button" className="boton boton-secundario" disabled={!datos.haySiguiente} onClick={() => setPagina(pagina + 1)}>Siguiente</button>
          </div>
        </div>
      </div>}
  </section>
}

function ConfirmarBaja({ api, paciente, eliminar, cerrar, resuelta }: {
  api: PortalApi; paciente: Paciente; eliminar: boolean; cerrar: () => void; resuelta: (baja: BajaPaciente) => void
}) {
  const [ocupado, setOcupado] = useState(false)
  const [error, setError] = useState('')

  async function confirmar() {
    if (ocupado) return
    setOcupado(true)
    setError('')
    try { resuelta(await api.darDeBajaPaciente(paciente.id, eliminar)) }
    catch (err) { setError(mensaje(err)) }
    finally { setOcupado(false) }
  }

  return <Modal titulo="Dar de baja la ficha" cerrar={cerrar} ocupado={ocupado}>
    <div className="modal-cuerpo">
      <p><strong>{paciente.nombres} {paciente.apellidos}</strong> · DNI {paciente.dni}</p>
      <p className="text-sm text-muted">{eliminar ? 'Una ficha sin citas ni historia clínica se eliminará. Si tiene esos vínculos, quedará inactiva.' : 'La ficha quedará inactiva y se conservarán sus datos, citas y consultas.'}</p>
      {error && <Aviso>{error}</Aviso>}
      <div className="modal-acciones">
        <button type="button" className="boton boton-secundario" disabled={ocupado} onClick={cerrar}>Volver</button>
        <button type="button" className="boton boton-peligro" disabled={ocupado} onClick={confirmar}>
          {ocupado ? 'Procesando…' : 'Confirmar baja'}
        </button>
      </div>
    </div>
  </Modal>
}
