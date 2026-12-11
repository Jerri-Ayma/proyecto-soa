import { useEffect, useState, type FormEvent } from 'react'
import { ShieldCheck, UserPlus } from 'lucide-react'
import { mensaje, nombreRol, type PortalApi, type Usuario } from './api'
import { Encabezado } from './Encabezado'
import { Aviso, Cargando, Modal } from './ui'

export default function Usuarios({ api }: { api: PortalApi }) {
  const [usuarios, setUsuarios] = useState<Usuario[]>([])
  const [consulta, setConsulta] = useState({ cargando: true, error: '' })
  const [version, actualizar] = useState(0)
  const [creando, setCreando] = useState(false)
  const [creado, setCreado] = useState('')

  useEffect(() => {
    const controller = new AbortController()
    setConsulta({ cargando: true, error: '' })
    api.usuarios(controller.signal).then(lista => {
      if (controller.signal.aborted) return
      setUsuarios(lista)
      setConsulta({ cargando: false, error: '' })
    }).catch(err => {
      if (!controller.signal.aborted) setConsulta({ cargando: false, error: mensaje(err) })
    })
    return () => controller.abort()
  }, [api, version])

  return <>
    <Encabezado titulo="Usuarios" descripcion="Consulta y crea cuentas para el personal del policlínico."
      accion={<button type="button" className="boton boton-primario" onClick={() => setCreando(true)}>
        <UserPlus size={18} aria-hidden />Nueva cuenta
      </button>} />
    {creado && <div className="mb-5"><Aviso exito>Cuenta {creado} creada. Ya puede iniciar sesión.</Aviso></div>}
    <section className="tarjeta" aria-labelledby="cuentas-titulo">
      <div className="tarjeta-cabecera"><ShieldCheck size={20} aria-hidden /><h2 id="cuentas-titulo">Cuentas del personal</h2></div>
      {consulta.cargando ? <Cargando texto="Consultando usuarios…" /> : consulta.error ? <div className="tarjeta-cuerpo space-y-3">
        <Aviso>{consulta.error}</Aviso><button type="button" className="boton boton-secundario"
          onClick={() => actualizar(v => v + 1)}>Volver a cargar</button>
      </div> : <div className="tabla-scroll"><table className="tabla">
        <thead><tr><th scope="col">Usuario</th><th scope="col">Rol</th><th scope="col">Estado</th></tr></thead>
        <tbody>{usuarios.map(u => <tr key={u.id}><th scope="row">{u.usuario}</th>
          <td>{nombreRol[u.rol]}</td>
          <td><span className={'estado ' + (u.activo ? 'estado-activo' : 'estado-cancelado')}>{u.activo ? 'Activa' : 'Inactiva'}</span></td></tr>)}</tbody>
      </table></div>}
    </section>
    {creando && <CrearCuenta api={api} cerrar={() => setCreando(false)} guardado={nombre => {
      setCreado(nombre)
      setCreando(false)
      actualizar(v => v + 1)
    }} />}
  </>
}

function CrearCuenta({ api, cerrar, guardado }: { api: PortalApi; cerrar: () => void; guardado: (nombre: string) => void }) {
  const [error, setError] = useState('')
  const [ocupado, setOcupado] = useState(false)
  async function crear(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    if (ocupado) return
    const form = new FormData(e.currentTarget)
    const rol = form.get('rol')
    if (rol !== 'RECEPCION' && rol !== 'MEDICO' && rol !== 'FARMACIA' && rol !== 'CAJA' && rol !== 'LABORATORIO') return
    setOcupado(true)
    setError('')
    try {
      const cuenta = await api.crearCuenta(String(form.get('usuario')), String(form.get('clave')), rol)
      guardado(cuenta.usuario)
    } catch (err) { setError(mensaje(err)) }
    finally { setOcupado(false) }
  }
  return <Modal titulo="Crear cuenta del personal" cerrar={cerrar} ocupado={ocupado}>
    <form className="modal-cuerpo" onSubmit={crear}>
      <label className="campo"><span>Usuario</span><input name="usuario" autoComplete="off" required autoFocus
        pattern={String.raw`[A-Za-z0-9][A-Za-z0-9._\-]{2,39}`} placeholder="Ej. recepcion" />
        <small>De 3 a 40 caracteres. Usa letras de la A a la Z, números, punto, guion o guion bajo.</small>
      </label>
      <label className="campo"><span>Contraseña nueva</span><input name="clave" type="password" autoComplete="new-password"
        required minLength={12} maxLength={128} /><small>Mínimo 12 caracteres.</small></label>
      <label className="campo"><span>Rol</span><select name="rol">
        <option value="RECEPCION">Recepción</option><option value="MEDICO">Médico</option>
        <option value="FARMACIA">Farmacia</option>
        <option value="CAJA">Caja</option>
        <option value="LABORATORIO">Laboratorio</option>
      </select></label>
      {error && <Aviso>{error}</Aviso>}
      <div className="modal-acciones">
        <button type="button" className="boton boton-secundario" onClick={cerrar} disabled={ocupado}>Volver</button>
        <button className="boton boton-primario" disabled={ocupado}>{ocupado ? 'Creando…' : 'Crear cuenta'}</button>
      </div>
    </form>
  </Modal>
}
