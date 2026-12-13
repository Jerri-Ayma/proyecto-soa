import { useEffect, useMemo, useState } from 'react'
import { Activity, CalendarDays, ChartColumn, ChevronRight, ClipboardPlus, ListTree, LogOut, Mail, Pill, Receipt, ShieldCheck, Stethoscope, TestTube, UsersRound } from 'lucide-react'
import { api, cerrarSesion, mensaje, nombreRol, renovarSesion, type Paciente, type PortalApi, type Sesion } from './api'
import { fechaCabecera } from './time'
import { Marca } from './ui'
import Login from './Login'
import { Pacientes, BuscarPaciente } from './Pacientes'
import Citas from './Citas'
import AgendaGeneral from './AgendaGeneral'
import Usuarios from './Usuarios'
import Clinica from './Clinica'
import Farmacia from './Farmacia'
import Caja from './Caja'
import BandejaNotificaciones from './BandejaNotificaciones'
import ReporteCitas from './ReporteCitas'
import Laboratorio from './Laboratorio'
import { Encabezado } from './Encabezado'
import EncuestaPaciente from './EncuestaPaciente'
import ProcesosAtencion from './ProcesosAtencion'
import Monitoreo from './Monitoreo'

type Pagina = 'pacientes' | 'citas' | 'agenda' | 'usuarios' | 'clinica' | 'farmacia' | 'caja' | 'correos' | 'reportes' | 'laboratorio' | 'procesos' | 'monitoreo'
type SesionActiva = Sesion & { usuario: string; vence: number }

export default function App() {
  if (window.location.pathname === '/encuesta') {
    return <EncuestaPaciente token={window.location.hash.slice(1)} />
  }
  return <AccesoPersonal />
}

function AccesoPersonal() {
  const [sesion, setSesion] = useState<SesionActiva | null>(null)
  const [motivo, setMotivo] = useState('')
  const servicios = useMemo(() => sesion && api(sesion.accessToken, () => {
    setMotivo('Tu sesión terminó. Ingresa de nuevo para continuar.')
    setSesion(actual => actual === sesion ? null : actual)
  }), [sesion])

  useEffect(() => {
    if (!sesion) return
    const timer = window.setTimeout(async () => {
      try {
        const datos = await renovarSesion(sesion.refreshToken)
        setSesion(actual => actual === sesion
          ? { ...datos, usuario: sesion.usuario, vence: Date.now() + datos.expiresIn * 1000 }
          : actual)
      } catch {
        setMotivo('Tu sesión terminó. Ingresa de nuevo para continuar.')
        setSesion(actual => actual === sesion ? null : actual)
      }
    }, Math.max(0, sesion.vence - Date.now() - 30_000))
    return () => window.clearTimeout(timer)
  }, [sesion])

  if (!sesion || !servicios) return <Login motivo={motivo} entrar={(usuario, datos) => {
    setMotivo('')
    setSesion({ ...datos, usuario, vence: Date.now() + datos.expiresIn * 1000 })
  }} />
  return <Portal sesion={sesion} api={servicios} salir={async () => {
    setMotivo('')
    setSesion(null)
    try { await cerrarSesion(sesion.accessToken) }
    catch (error) { setMotivo('Se cerró el portal, pero el servidor no pudo confirmar el cierre. ' + mensaje(error)) }
  }} />
}

function Portal({ sesion, api, salir }: { sesion: SesionActiva; api: PortalApi; salir: () => void }) {
  const admin = sesion.rol === 'ADMIN'
  const medico = sesion.rol === 'MEDICO'
  const farmacia = sesion.rol === 'FARMACIA'
  const caja = sesion.rol === 'CAJA'
  const laboratorio = sesion.rol === 'LABORATORIO'
  const [pagina, setPagina] = useState<Pagina>(
    admin ? 'usuarios' : medico ? 'clinica' : farmacia ? 'farmacia' : caja ? 'caja' : laboratorio ? 'laboratorio' : 'pacientes',
  )
  const [paciente, setPaciente] = useState<Paciente | null>(null)
  const [abrirReserva, setAbrirReserva] = useState(false)
  const nav = admin ? [
    { id: 'usuarios', titulo: 'Usuarios', icono: ShieldCheck },
    { id: 'pacientes', titulo: 'Pacientes', icono: UsersRound },
    { id: 'reportes', titulo: 'Reportes', icono: ChartColumn },
    { id: 'procesos', titulo: 'Procesos', icono: ListTree },
    { id: 'monitoreo', titulo: 'Monitoreo', icono: Activity },
    { id: 'correos', titulo: 'Correo de prueba', icono: Mail },
  ] as const :
    medico ? [{ id: 'clinica', titulo: 'Atención médica', icono: Stethoscope }] as const :
    farmacia ? [{ id: 'farmacia', titulo: 'Farmacia', icono: Pill }] as const :
    laboratorio ? [{ id: 'laboratorio', titulo: 'Laboratorio', icono: TestTube }] as const :
    caja ? [{ id: 'caja', titulo: 'Caja', icono: Receipt }] as const : [
    { id: 'pacientes', titulo: 'Pacientes', icono: UsersRound },
    { id: 'citas', titulo: 'Citas', icono: CalendarDays },
    { id: 'agenda', titulo: 'Agenda general', icono: ListTree },
  ] as const

  function irCitas(reservar: boolean) {
    setAbrirReserva(reservar)
    setPagina('citas')
  }

  return <div className="portal">
    <aside className="lateral">
      <Marca />
      <nav className="lateral-nav" aria-label="Navegación principal">
        {nav.map(({ id, titulo, icono: Icono }) => <button key={id} type="button"
          className={'nav-boton' + (pagina === id ? ' activo' : '')}
          aria-current={pagina === id ? 'page' : undefined}
          onClick={() => { setAbrirReserva(false); setPagina(id) }}>
          <Icono size={19} strokeWidth={1.9} aria-hidden /><span>{titulo}</span><ChevronRight size={15} className="nav-flecha" aria-hidden />
        </button>)}
      </nav>
      <div className="usuario">
        <span className="usuario-avatar" aria-hidden>{sesion.usuario.slice(0, 2).toUpperCase()}</span>
        <span className="usuario-datos"><strong>{sesion.usuario}</strong><small>{nombreRol[sesion.rol]}</small></span>
        <button type="button" className="boton-icono" onClick={salir} aria-label="Cerrar sesión" title="Cerrar sesión"><LogOut size={18} aria-hidden /></button>
      </div>
    </aside>
    <div className="portal-derecha">
      <header className="barra-superior">
        <span className="barra-area"><ClipboardPlus size={17} aria-hidden />
          {admin ? 'Administración' : medico ? 'Consulta médica' : farmacia ? 'Farmacia' : caja ? 'Caja' : laboratorio ? 'Laboratorio' : 'Admisión'}</span>
        <time className="barra-fecha"><CalendarDays size={16} aria-hidden />{fechaCabecera()}</time>
      </header>
      <main className="workspace">
        {pagina === 'usuarios' ? <Usuarios api={api} /> :
          pagina === 'reportes' ? <ReporteCitas api={api} /> :
          pagina === 'procesos' ? <ProcesosAtencion api={api} /> :
          pagina === 'monitoreo' ? <Monitoreo api={api} /> :
          pagina === 'correos' ? <>
            <Encabezado titulo="Correo de prueba" descripcion="Buzón local para pacientes ficticios con dirección .test. Los mensajes se conservan en PostgreSQL." />
            <BandejaNotificaciones api={api} bandeja="correos" />
          </> :
          pagina === 'clinica' ? <Clinica api={api} /> :
          pagina === 'farmacia' ? <Farmacia api={api} /> :
          pagina === 'caja' ? <Caja api={api} /> :
          pagina === 'laboratorio' ? <Laboratorio api={api} /> :
          pagina === 'agenda' ? <AgendaGeneral api={api} /> :
          pagina === 'pacientes' ? <Pacientes api={api} administrar={admin} paciente={paciente} seleccionar={setPaciente} irCitas={irCitas} /> :
          paciente ? <Citas key={paciente.id} api={api} paciente={paciente} abrirReserva={abrirReserva}
            volver={() => setPagina('pacientes')} /> :
            <><Encabezado titulo="Citas" descripcion="Busca al paciente para consultar su agenda y reservar un turno." />
              <BuscarPaciente api={api} seleccionar={setPaciente} paciente={null} /></>}
      </main>
    </div>
  </div>
}
