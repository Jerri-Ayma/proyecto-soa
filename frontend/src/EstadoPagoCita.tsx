import type { Cita } from './api'

export function EstadoPagoCita({ cita }: { cita: Cita }) {
  if (cita.pagoRegistrado) return <span className="estado estado-atendido">Pagada</span>
  if (cita.estado === 'PROGRAMADA') return <span className="estado estado-activo">Pendiente de pago</span>
  return <span className="text-sm text-muted">Sin pago registrado</span>
}
