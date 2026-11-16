'use client'

import { ReactNode, createContext, useContext, useCallback, useEffect, useState } from 'react'
import { usePathname, useRouter } from 'next/navigation'
import type { UsuarioContexto } from '@/lib/auth-types'

import { ApiError, apiRequest } from '@/lib/api'
import { Button } from '@/components/dashboard/buttons'
import { LoadingState } from '@/components/dashboard/ui-states'

type CurrentUser = UsuarioContexto

const UsuarioContext = createContext<CurrentUser | null>(null)
export function useUsuarioAtual() { return useContext(UsuarioContext) }

type AuthStatus = 'checking' | 'authenticated' | 'unavailable'

function clearSession() {
  localStorage.removeItem('auth_token')
  localStorage.removeItem('auth_user')
}

export function DashboardAuthGuard({ children }: { children: ReactNode }) {
  const router = useRouter()
  const pathname = usePathname()
  const [status, setStatus] = useState<AuthStatus>('checking')
  const [retryCount, setRetryCount] = useState(0)
  const [usuario, setUsuario] = useState<CurrentUser | null>(null)

  const redirectToLogin = useCallback(() => {
    setStatus('checking')
    clearSession()
    router.replace('/login')
  }, [router])

  useEffect(() => {
    let isActive = true
    let requestId = 0

    async function validateSession(background = false) {
      const currentRequest = ++requestId
      const token = localStorage.getItem('auth_token')
      if (!token) {
        redirectToLogin()
        return
      }

      if (!background) setStatus('checking')

      try {
        const user = await apiRequest<CurrentUser>('/autenticacao/usuario-atual')

        if (!isActive || currentRequest !== requestId || localStorage.getItem('auth_token') !== token) return
        if (user.ativo !== true || !user.empresa || user.empresa.status !== 'ativo' || !['proprietario', 'administrador', 'membro'].includes(user.perfil)) {
          redirectToLogin()
          return
        }

        localStorage.setItem('auth_user', JSON.stringify(user))
        if (isActive) {
          setUsuario(user)
          setStatus('authenticated')
        }
      } catch (error) {
        if (!isActive || currentRequest !== requestId || localStorage.getItem('auth_token') !== token) {
          return
        }

        if (error instanceof ApiError && error.status === 401) {
          redirectToLogin()
          return
        }

        setStatus('unavailable')
      }
    }

    const expireSession = () => {
      isActive = false
      ++requestId
      setUsuario(null)
      redirectToLogin()
    }
    const revalidate = () => { if (isActive) void validateSession(true) }
    const blockAndRevalidate = () => { void validateSession() }
    void validateSession()
    window.addEventListener('sessao-expirada', expireSession)
    window.addEventListener('focus', revalidate)
    window.addEventListener('assinatura-bloqueada', blockAndRevalidate)

    return () => {
      isActive = false
      window.removeEventListener('sessao-expirada', expireSession)
      window.removeEventListener('focus', revalidate)
      window.removeEventListener('assinatura-bloqueada', blockAndRevalidate)
    }
  }, [redirectToLogin, retryCount])

  if (status === 'authenticated') {
    if (usuario?.assinatura?.acesso_ativo === true || pathname === '/dashboard/configuracoes') {
      return <UsuarioContext.Provider value={usuario}>{children}</UsuarioContext.Provider>
    }
    return (
      <main className="flex min-h-screen items-center justify-center bg-background px-6">
        <section className="w-full max-w-lg rounded-2xl border border-border bg-card p-8" aria-labelledby="assinatura-bloqueada">
          <h1 id="assinatura-bloqueada" className="text-xl font-semibold">Assinatura sem acesso ativo</h1>
          <p className="mt-3 text-muted-foreground">Operações da empresa indisponíveis. Sua sessão permanece ativa.</p>
          <p className="mt-2 text-sm">Situação: {usuario?.assinatura?.status ?? 'não disponível'}</p>
          <div className="mt-6 flex flex-wrap gap-3">
            <Button onClick={() => setRetryCount(current => current + 1)}>Verificar novamente</Button>
            <Button variant="outline" onClick={() => router.replace('/dashboard/configuracoes')}>Configurações</Button>
            <Button variant="outline" onClick={redirectToLogin}>Sair</Button>
          </div>
        </section>
      </main>
    )
  }

  if (status === 'unavailable') {
    return (
      <main className="flex min-h-screen items-center justify-center bg-background px-6">
        <div className="w-full max-w-md rounded-2xl border border-border bg-card p-8 text-center">
          <h1 className="text-xl font-semibold text-foreground">Não foi possível validar sua sessão</h1>
          <p className="mt-2 text-sm leading-6 text-muted-foreground">
            Verifique se o servidor está disponível e tente novamente.
          </p>
          <div className="mt-6 flex flex-col justify-center gap-3 sm:flex-row">
            <Button type="button" onClick={() => setRetryCount((current) => current + 1)}>
              Tentar novamente
            </Button>
            <Button type="button" variant="outline" onClick={redirectToLogin}>
              Voltar ao login
            </Button>
          </div>
        </div>
      </main>
    )
  }

  return (
    <main
      className="flex min-h-screen items-center justify-center bg-background"
      aria-label="Validando sessão"
    >
      <div className="w-full max-w-3xl px-6"><LoadingState message="Validando sua sessão..." /></div>
    </main>
  )
}
