import { useEffect, useId, useRef, type ReactNode } from 'react'
import { AlertCircle, CircleCheck, LoaderCircle, Plus, X } from 'lucide-react'

export function Marca({ inversa = false }: { inversa?: boolean }) {
  return <div className={'marca' + (inversa ? ' marca-inversa' : '')}>
    <span className="marca-icono"><Plus size={25} strokeWidth={2.7} aria-hidden /></span>
    <span><span className="marca-nombre">Solidaridad</span><span className="marca-tipo">POLICLÍNICO</span></span>
  </div>
}

export function Aviso({ children, exito = false }: { children: ReactNode; exito?: boolean }) {
  const Icono = exito ? CircleCheck : AlertCircle
  return <div className={exito ? 'aviso aviso-exito' : 'aviso aviso-error'} role={exito ? 'status' : 'alert'}>
    <Icono size={18} aria-hidden /><span>{children}</span>
  </div>
}

export function Cargando({ texto }: { texto: string }) {
  return <div className="cargando" role="status"><LoaderCircle size={18} className="animate-spin" aria-hidden />{texto}</div>
}

export function Modal({ titulo, children, cerrar, ocupado = false }: {
  titulo: string; children: ReactNode; cerrar: () => void; ocupado?: boolean
}) {
  const ref = useRef<HTMLDialogElement>(null)
  const id = useId()
  useEffect(() => {
    const modal = ref.current
    modal?.showModal()
    return () => modal?.close()
  }, [])
  return <dialog className="modal" ref={ref} aria-labelledby={id} onCancel={evento => {
    evento.preventDefault()
    if (!ocupado) cerrar()
  }}>
    <div className="modal-cabecera">
      <h2 id={id}>{titulo}</h2>
      <button className="boton-icono" type="button" disabled={ocupado} onClick={cerrar} aria-label="Cerrar ventana">
        <X size={20} aria-hidden />
      </button>
    </div>
    {children}
  </dialog>
}
