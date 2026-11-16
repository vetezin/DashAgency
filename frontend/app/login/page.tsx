'use client'

import { useState } from 'react'
import Link from 'next/link'
import { useRouter } from 'next/navigation'
import { LogIn } from 'lucide-react'

import { Button } from '@/components/dashboard/buttons'
import type { UsuarioContexto } from '@/lib/auth-types'

export default function LoginPage() {
  const router = useRouter()
  const [identifier, setIdentifier] = useState('')
  const [password, setPassword] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [isLoading, setIsLoading] = useState(false)
  const [errorMessage, setErrorMessage] = useState('')

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault()
    setErrorMessage('')
    setIsLoading(true)

    try {
      const response = await fetch('/backend-api/api/autenticacao/entrar', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ identificador: identifier, senha: password }),
      })

      if (!response.ok) {
        setErrorMessage(response.status === 401 ? 'Credenciais inválidas.' : 'Serviço indisponível. Tente novamente.')
        return
      }

      const data = (await response.json()) as {
        token_acesso: string
        usuario: UsuarioContexto
      }

      localStorage.setItem('auth_token', data.token_acesso)
      localStorage.setItem('auth_user', JSON.stringify(data.usuario))

      router.push(data.usuario.assinatura?.acesso_ativo ? '/dashboard' : '/dashboard/configuracoes')
    } catch (error) {
      setErrorMessage(error instanceof Error ? error.message : 'Não foi possível conectar ao backend.')
    } finally {
      setIsLoading(false)
    }
  }

  return (
    <div className="min-h-screen bg-background px-6 py-10">
      <div className="mx-auto flex min-h-[calc(100vh-5rem)] max-w-6xl items-center justify-center">
        <div className="relative w-full max-w-md">
          <div className="absolute -left-10 top-10 h-32 w-32 rounded-full bg-primary/10 blur-3xl" />
          <div className="absolute -right-6 bottom-8 h-28 w-28 rounded-full bg-info/10 blur-3xl" />

          <div className="relative rounded-[2rem] border border-border bg-card/95 p-8 shadow-2xl backdrop-blur sm:p-10">
            <div className="mb-10 flex items-start justify-between gap-4">
              <div className="flex items-center justify-center gap-3">
                <div className="flex h-11 w-11 items-center justify-center rounded-2xl bg-primary">
                  <span className="font-bold text-primary-foreground">FA</span>
                </div>
                <span className="text-xl font-semibold text-foreground">FinAgency</span>
              </div>

              <Link
                href="/"
                className="inline-flex items-center gap-2 text-sm text-primary transition-colors hover:text-primary/80"
              >
                <span aria-hidden="true">←</span>
                <span>Voltar</span>
              </Link>
            </div>

            <div className="mb-8 text-center">
              <h1 className="text-3xl font-semibold text-foreground">Bem-vindo de volta</h1>
              <p className="mt-3 text-sm leading-6 text-muted-foreground sm:text-base">
                Entre com suas credenciais para acessar o painel da sua empresa.
              </p>
            </div>

            <form onSubmit={handleSubmit} className="space-y-5">
              <div className="space-y-1.5">
                <label htmlFor="identifier" className="block text-sm font-medium text-foreground">
                  Usuário ou e-mail
                </label>
                <input
                  id="identifier"
                  type="text"
                  autoComplete="nome_usuario"
                  value={identifier}
                  onChange={(e) => setIdentifier(e.target.value)}
                  placeholder="seu.usuario ou email@empresa.com"
                  required
                  className="w-full rounded-xl border border-border bg-input px-4 py-3 text-foreground transition-colors placeholder:text-muted-foreground focus:border-transparent focus:outline-none focus:ring-2 focus:ring-ring"
                />
              </div>

              <div className="space-y-1.5">
                <label htmlFor="password" className="block text-sm font-medium text-foreground">
                  Senha
                </label>
                <div className="relative">
                  <input
                    id="password"
                    type={showPassword ? 'text' : 'password'}
                    value={password}
                    onChange={(e) => setPassword(e.target.value)}
                    placeholder="Digite sua senha"
                    required
                    className="w-full rounded-xl border border-border bg-input px-4 py-3 pr-16 text-foreground transition-colors placeholder:text-muted-foreground focus:border-transparent focus:outline-none focus:ring-2 focus:ring-ring"
                  />
                  <button
                    type="button"
                    onClick={() => setShowPassword(!showPassword)}
                    className="absolute right-4 top-1/2 -translate-y-1/2 text-sm text-muted-foreground transition-colors hover:text-foreground"
                  >
                    {showPassword ? 'Ocultar' : 'Mostrar'}
                  </button>
                </div>
              </div>

              <Button
                type="submit"
                size="lg"
                isLoading={isLoading}
                leadingIcon={<LogIn className="h-4 w-4" aria-hidden="true" />}
                className="w-full rounded-xl"
              >
                {isLoading ? 'Entrando...' : 'Entrar'}
              </Button>

              {errorMessage && (
                <div className="rounded-xl border border-destructive/30 bg-destructive/10 px-4 py-3 text-sm text-destructive">
                  {errorMessage}
                </div>
              )}
            </form>

            <p className="mt-8 text-center text-sm text-muted-foreground">
              Ainda não tem uma conta?{' '}
              <Link href="/cadastro" className="font-medium text-primary transition-colors hover:text-primary/80">
                Criar nova conta
              </Link>
            </p>
          </div>
        </div>
      </div>
    </div>
  )
}
