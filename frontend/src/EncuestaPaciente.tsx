import { useState, type FormEvent } from 'react'
import { ApiError, mensaje, responderEncuesta } from './api'
import { Aviso, Marca } from './ui'

const formatoToken = /^[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}$/

export default function EncuestaPaciente({ token }: { token: string }) {
  const [calificacion, setCalificacion] = useState<number | null>(null)
  const [estado, setEstado] = useState<'lista' | 'enviando' | 'enviada' | 'cerrada'>('lista')
  const [error, setError] = useState('')
  const ocupada = estado === 'enviando'

  async function enviar(evento: FormEvent) {
    evento.preventDefault()
    if (estado !== 'lista' || calificacion === null) return
    setEstado('enviando')
    setError('')
    try {
      await responderEncuesta(token, calificacion)
      setEstado('enviada')
    } catch (err) {
      setError(mensaje(err))
      setEstado(err instanceof ApiError && err.status === 410 ? 'cerrada' : 'lista')
    }
  }

  return <main className="grid min-h-dvh place-items-center bg-papel p-4">
    <section className="tarjeta w-full max-w-lg space-y-6 p-6 sm:p-8" aria-labelledby="titulo-encuesta">
      <Marca />
      <h1 id="titulo-encuesta" className="font-display text-3xl font-extrabold tracking-tight">Encuesta de atención</h1>
      {!formatoToken.test(token) ? <Aviso>El enlace de la encuesta está incompleto o no es válido.</Aviso> :
        estado === 'enviada' ? <Aviso exito>Gracias. Tu respuesta quedó registrada.</Aviso> :
          estado === 'cerrada' ? <Aviso>{error}</Aviso> :
            <form className="space-y-5" onSubmit={enviar}>
              <fieldset disabled={ocupada}>
                <legend className="font-semibold">¿Qué tan satisfecho quedaste con la atención recibida?</legend>
                <div className="mt-3 flex flex-wrap gap-2">
                  {[1, 2, 3, 4, 5].map(valor => <label key={valor} className="relative cursor-pointer">
                    <input type="radio" name="satisfaccion" className="peer sr-only" value={valor}
                      checked={calificacion === valor} onChange={() => setCalificacion(valor)} />
                    <span className="grid size-11 place-items-center rounded-lg border border-linea text-sm font-semibold
                      peer-checked:border-violeta peer-checked:bg-papel peer-checked:text-violeta
                      peer-focus-visible:outline-2 peer-focus-visible:outline-offset-2 peer-focus-visible:outline-violeta">{valor}</span>
                  </label>)}
                </div>
                <p className="mt-2 text-sm text-muted">1 significa muy insatisfecho y 5 muy satisfecho.</p>
              </fieldset>
              {error && <Aviso>{error}</Aviso>}
              <button className="boton boton-primario w-full justify-center" disabled={ocupada || calificacion === null}>
                {ocupada ? 'Enviando…' : 'Enviar respuesta'}
              </button>
            </form>}
    </section>
  </main>
}
