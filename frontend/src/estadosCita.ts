export const estadosCita = {
  PROGRAMADA: { etiqueta: 'Programada', filtro: 'Programadas', estilo: 'estado-activo' },
  ATENDIDA: { etiqueta: 'Atendida', filtro: 'Atendidas', estilo: 'estado-atendido' },
  CANCELADA: { etiqueta: 'Cancelada', filtro: 'Canceladas', estilo: 'estado-cancelado' },
  NO_ASISTIO: { etiqueta: 'No asistió', filtro: 'Inasistencias', estilo: 'estado-cancelado' },
} as const
