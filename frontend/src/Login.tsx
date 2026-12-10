import { useState, type FormEvent } from 'react'
import { ArrowRight, Eye, EyeOff, LockKeyhole, UserRound } from 'lucide-react'
import { ApiError, login, mensaje, type Sesion } from './api'
import { Aviso, Marca } from './ui'

export default function Login({ entrar, motivo }: { entrar: (usuario: string, sesion: Sesion) => void; motivo: string }) {
  const [usuario, setUsuario] = useState('')
  const [clave, setClave] = useState('')
  const [visible, setVisible] = useState(false)
  const [cargando, setCargando] = useState(false)
  const [error, setError] = useState('')

  async function autenticar(event: FormEvent) {
    event.preventDefault()
    if (cargando) return
    setCargando(true)
    setError('')
    try {
      const cuenta = usuario.trim().toLowerCase()
      const sesion = await login(cuenta, clave)
      entrar(cuenta, sesion)
    } catch (e) {
      setError(e instanceof ApiError && e.status === 401 ? 'El usuario o la contraseña no son válidos.' : mensaje(e))
    } finally {
      setCargando(false)
    }
  }

  return <main className="inicio">
    <div className="inicio-card">
      <section className="inicio-identidad" aria-label="Policlínico Solidaridad">
        <Marca inversa />
        <div className="inicio-grafica" aria-hidden><i /><i /><i /><b /><span>+</span></div>
        <div className="inicio-titulo">
          <span className="inicio-linea" aria-hidden />
          <h1>Portal de<br />{' '}admisión.</h1>
          <p>Pacientes y citas del policlínico en un solo lugar.</p>
        </div>
      </section>
      <section className="inicio-acceso">
        <div className="inicio-form">
          <span className="inicio-candado" aria-hidden><LockKeyhole size={24} strokeWidth={1.8} /></span>
          <h2>Iniciar sesión</h2>
          <p className="muted">Accede con tu cuenta del personal.</p>
          <form onSubmit={autenticar} className="space-y-5">
            <label className="campo">
              <span>Usuario</span>
              <span className="input-icono">
                <UserRound size={18} aria-hidden />
                <input autoComplete="username" required maxLength={40} placeholder="Tu usuario" value={usuario}
                  onChange={e => setUsuario(e.target.value)} />
              </span>
            </label>
            <label className="campo">
              <span>Contraseña</span>
              <span className="input-icono">
                <LockKeyhole size={18} aria-hidden />
                <input autoComplete="current-password" type={visible ? 'text' : 'password'} required maxLength={128}
                  placeholder="Tu contraseña" value={clave} onChange={e => setClave(e.target.value)} />
                <button type="button" className="boton-icono" aria-label={visible ? 'Ocultar contraseña' : 'Mostrar contraseña'}
                  onClick={() => setVisible(!visible)}>
                  {visible ? <EyeOff size={18} /> : <Eye size={18} />}
                </button>
              </span>
            </label>
            {(error || motivo) && <Aviso>{error || motivo}</Aviso>}
            <button className="boton boton-primario w-full" disabled={cargando}>
              {cargando ? 'Ingresando…' : 'Ingresar'} <ArrowRight size={18} aria-hidden />
            </button>
          </form>
        </div>
      </section>
    </div>
  </main>
}
