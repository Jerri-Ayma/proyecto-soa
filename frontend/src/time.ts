const lima = 'America/Lima'
const calendario = new Intl.DateTimeFormat('es-PE', {
  timeZone: lima, weekday: 'long', day: 'numeric', month: 'long',
})
const formatoDia = new Intl.DateTimeFormat('es-PE', {
  timeZone: lima, day: 'numeric', month: 'short', year: 'numeric',
})
const formatoFechaHora = new Intl.DateTimeFormat('es-PE', { timeZone: lima, dateStyle: 'medium', timeStyle: 'short' })

export function hoyEnLima() {
  const partes = new Intl.DateTimeFormat('en-CA', {
    timeZone: lima, year: 'numeric', month: '2-digit', day: '2-digit',
  }).formatToParts(new Date())
  return ['year', 'month', 'day'].map(tipo => partes.find(p => p.type === tipo)!.value).join('-')
}

export const fechaCabecera = () => calendario.format(new Date())
export const fechaHora = (fecha: string) => formatoFechaHora.format(new Date(fecha))
export const fechaCita = (inicio: string) => formatoDia.format(new Date(inicio + '-05:00'))
export const horaCorta = (hora: string) => hora.slice(0, 5)
export const horaCita = (inicio: string) => horaCorta(inicio.slice(11))
export const sePuedeEditar = (inicio: string) => new Date(inicio + '-05:00').getTime() > Date.now()
export const turnoTerminado = (inicio: string) => new Date(inicio + '-05:00').getTime() + 30 * 60_000 <= Date.now()
