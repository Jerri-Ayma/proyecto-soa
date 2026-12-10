import type { ReactNode } from 'react'

export function Encabezado({ titulo, descripcion, accion }: { titulo: string; descripcion: string; accion?: ReactNode }) {
  return <header className="vista-cabecera"><div><h1>{titulo}</h1><p>{descripcion}</p></div>{accion}</header>
}
