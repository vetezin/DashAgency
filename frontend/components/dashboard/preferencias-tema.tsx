'use client'

import { createContext, useContext, useEffect, useRef, useState, type ReactNode } from 'react'
import { Moon, Sun } from 'lucide-react'
import { apiRequest } from '@/lib/api'
import { Skeleton } from '@/components/ui/skeleton'

type Preferencias = { modo_escuro: boolean }
type ContextoTema = {
  escuro: boolean
  ocupado: boolean
  carregando: boolean
  erro: string
  alternar: () => Promise<void>
  carregar: () => Promise<void>
}

const TemaContext = createContext<ContextoTema | null>(null)

export function PreferenciasTema({ children }: { children: ReactNode }) {
  const [escuro, setEscuro] = useState(false)
  const [ocupado, setOcupado] = useState(true)
  const [carregando, setCarregando] = useState(true)
  const [erro, setErro] = useState('')
  const ativo = useRef(false)
  const gravando = useRef(false)

  function aplicar(valor: boolean) {
    document.documentElement.classList.toggle('dark', valor)
    setEscuro(valor)
  }

  async function carregar() {
    setCarregando(true)
    setOcupado(true)
    setErro('')
    try {
      const preferencias = await apiRequest<Preferencias>('/usuario/preferencias')
      if (ativo.current) aplicar(preferencias.modo_escuro)
    } catch {
      if (ativo.current) setErro('Não foi possível carregar seu tema. Tente novamente.')
    } finally {
      if (ativo.current) { setOcupado(false); setCarregando(false) }
    }
  }

  useEffect(() => {
    ativo.current = true
    void carregar()
    return () => {
      ativo.current = false
      document.documentElement.classList.remove('dark')
    }
  }, [])

  async function alternar() {
    if (gravando.current || ocupado) return
    gravando.current = true
    setOcupado(true)
    setErro('')
    const anterior = escuro
    aplicar(!anterior)
    try {
      const preferencias = await apiRequest<Preferencias>('/usuario/preferencias', {
        method: 'PUT',
        body: JSON.stringify({ modo_escuro: !anterior }),
      })
      if (ativo.current) aplicar(preferencias.modo_escuro)
    } catch {
      if (ativo.current) {
        aplicar(anterior)
        setErro('Não foi possível salvar seu tema. Tente novamente.')
      }
    } finally {
      gravando.current = false
      if (ativo.current) setOcupado(false)
    }
  }

  return (
    <TemaContext.Provider value={{ escuro, ocupado, carregando, erro, alternar, carregar }}>
      {children}
    </TemaContext.Provider>
  )
}

export function ControleTema({ compacto = false }: { compacto?: boolean }) {
  const tema = useContext(TemaContext)
  if (!tema) return null
  if (tema.carregando) return <div role="status" aria-label="Carregando preferência de tema" aria-busy="true"><Skeleton className={compacto ? 'h-9 w-9' : 'h-9 w-full'} /></div>
  return (
    <div className={compacto ? 'flex items-center gap-1' : 'flex w-full flex-col gap-2'}>
      <button
        type="button"
        role="switch"
        aria-checked={tema.escuro}
        aria-label="Modo escuro"
        disabled={tema.ocupado}
        onClick={() => void tema.alternar()}
        title={tema.escuro ? 'Ativar modo claro' : 'Ativar modo escuro'}
        className={`flex items-center rounded-lg border border-sidebar-border text-sidebar-foreground transition-colors hover:bg-sidebar-accent disabled:cursor-wait disabled:opacity-50 ${
          compacto
            ? 'h-9 w-auto gap-2 px-3 justify-between lg:w-9 lg:gap-0 lg:px-0 lg:justify-center'
            : 'w-full justify-between px-3 py-2'
        }`}
      >
        <Sun className={`h-4 w-4 shrink-0 ${tema.escuro ? 'opacity-40' : ''}`} aria-hidden="true" />
        <span className={`text-xs font-medium ${compacto ? 'lg:hidden' : ''}`}>
          {tema.escuro ? 'Modo escuro' : 'Modo claro'}
        </span>
        <Moon className={`h-4 w-4 shrink-0 ${tema.escuro ? '' : 'opacity-40'}`} aria-hidden="true" />
      </button>
      {tema.erro && (
        compacto ? (
          <span className="h-1.5 w-1.5 shrink-0 rounded-full bg-warning" title={tema.erro} aria-label={tema.erro} />
        ) : (
          <div className="text-xs text-sidebar-foreground">
            <p role="alert">{tema.erro}</p>
            <button type="button" disabled={tema.ocupado} className="mt-1 underline" onClick={() => void tema.carregar()}>Recarregar preferência</button>
          </div>
        )
      )}
    </div>
  )
}
