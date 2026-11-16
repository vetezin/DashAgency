'use client'

import { useState } from 'react'
import Link from 'next/link'
import { UserPlus } from 'lucide-react'

import { Button } from '@/components/dashboard/buttons'

type RegisterResponse = {
  empresa_id: number
  usuario_id: number
  assinatura_id: number
  status: string
  mensagem: string
}

type ApiErrorDetail =
  | string
  | {
      mensagem?: string
      localizacao?: Array<string | number>
    }
  | Array<{
      mensagem?: string
      localizacao?: Array<string | number>
    }>

function getErrorMessage(detalhe: ApiErrorDetail | undefined): string {
  if (typeof detalhe === 'string') {
    return detalhe
  }

  if (Array.isArray(detalhe) && detalhe.length > 0 && detalhe[0]?.mensagem) {
    return detalhe[0].mensagem
  }

  if (detalhe && typeof detalhe === 'object' && 'mensagem' in detalhe && typeof detalhe.mensagem === 'string') {
    return detalhe.mensagem
  }

  return 'Não foi possível concluir o cadastro.'
}

export default function CadastroPage() {
  const [companyName, setCompanyName] = useState('')
  const [userName, setUserName] = useState('')
  const [nome_usuario, setUsername] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [isLoading, setIsLoading] = useState(false)
  const [errorMessage, setErrorMessage] = useState('')
  const [successMessage, setSuccessMessage] = useState('')

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault()
    setErrorMessage('')
    setSuccessMessage('')
    setIsLoading(true)

    try {
      const response = await fetch('/backend-api/api/autenticacao/cadastrar-empresa', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          nome_empresa: companyName,
          nome_responsavel: userName,
          nome_usuario,
          email,
          senha: password,
        }),
      })

      if (!response.ok) {
        const errorData = (await response.json().catch(() => null)) as { detalhe?: ApiErrorDetail } | null
        setErrorMessage(getErrorMessage(errorData?.detalhe))
        return
      }

      const data = (await response.json()) as RegisterResponse
      setSuccessMessage(data.mensagem)
      setCompanyName('')
      setUserName('')
      setUsername('')
      setEmail('')
      setPassword('')
    } catch (error) {
      setErrorMessage(error instanceof Error ? error.message : 'Não foi possível conectar ao backend.')
    } finally {
      setIsLoading(false)
    }
  }

  return (
    <div className="min-h-screen bg-background flex items-center justify-center px-6 py-12">
      <div className="w-full max-w-2xl rounded-[2rem] border border-border bg-card p-8 lg:p-10">
        <div className="flex items-center gap-3 mb-8">
          <div className="w-10 h-10 rounded-xl bg-primary flex items-center justify-center">
            <span className="text-primary-foreground font-bold">FA</span>
          </div>
          <span className="text-foreground font-semibold text-xl">FinAgency</span>
        </div>

        <div className="mb-8">
          <h1 className="text-2xl font-semibold text-foreground mb-2">Criar nova conta</h1>
          <p className="text-muted-foreground">
            Cadastre a empresa e o usuário proprietário. A assinatura será criada com status pendente para ativação manual.
          </p>
        </div>

        <form onSubmit={handleSubmit} className="space-y-5">
          <div className="grid gap-5 sm:grid-cols-2">
            <div className="space-y-1.5 sm:col-span-2">
              <label htmlFor="nome_empresa" className="block text-sm font-medium text-foreground">
                Nome da empresa
              </label>
              <input
                id="nome_empresa"
                value={companyName}
                onChange={(e) => setCompanyName(e.target.value)}
                required
                placeholder="Nome da empresa"
                className="w-full px-4 py-3 bg-input border border-border rounded-lg text-foreground placeholder:text-muted-foreground focus:outline-none focus:ring-2 focus:ring-ring focus:border-transparent transition-colors"
              />
            </div>

            <div className="space-y-1.5">
              <label htmlFor="user_name" className="block text-sm font-medium text-foreground">
                Nome do responsável
              </label>
              <input
                id="user_name"
                value={userName}
                onChange={(e) => setUserName(e.target.value)}
                required
                placeholder="Nome completo"
                className="w-full px-4 py-3 bg-input border border-border rounded-lg text-foreground placeholder:text-muted-foreground focus:outline-none focus:ring-2 focus:ring-ring focus:border-transparent transition-colors"
              />
            </div>

            <div className="space-y-1.5">
              <label htmlFor="email" className="block text-sm font-medium text-foreground">
                E-mail
              </label>
              <input
                id="email"
                type="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                required
                placeholder="email@empresa.com"
                className="w-full px-4 py-3 bg-input border border-border rounded-lg text-foreground placeholder:text-muted-foreground focus:outline-none focus:ring-2 focus:ring-ring focus:border-transparent transition-colors"
              />
            </div>

            <div className="space-y-1.5 sm:col-span-2">
              <label htmlFor="nome_usuario" className="block text-sm font-medium text-foreground">
                Usuário
              </label>
              <input
                id="nome_usuario"
                value={nome_usuario}
                onChange={(e) => setUsername(e.target.value.toLowerCase())}
                required
                minLength={3}
                maxLength={30}
                pattern="[a-z0-9._-]+"
                autoComplete="nome_usuario"
                placeholder="seu.usuario"
                className="w-full px-4 py-3 bg-input border border-border rounded-lg text-foreground placeholder:text-muted-foreground focus:outline-none focus:ring-2 focus:ring-ring focus:border-transparent transition-colors"
              />
              <p className="text-xs text-muted-foreground">
                Use letras, números, ponto, hífen ou sublinhado.
              </p>
            </div>

            <div className="space-y-1.5 sm:col-span-2">
              <label htmlFor="password" className="block text-sm font-medium text-foreground">
                Senha
              </label>
              <input
                id="password"
                type="password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                required
                minLength={8}
                placeholder="Mínimo de 8 caracteres"
                className="w-full px-4 py-3 bg-input border border-border rounded-lg text-foreground placeholder:text-muted-foreground focus:outline-none focus:ring-2 focus:ring-ring focus:border-transparent transition-colors"
              />
            </div>

            <Button
              type="submit"
              size="lg"
              isLoading={isLoading}
              leadingIcon={<UserPlus className="h-4 w-4" aria-hidden="true" />}
              className="w-full sm:col-span-2"
            >
              {isLoading ? 'Criando conta...' : 'Criar nova conta'}
            </Button>
          </div>

          {errorMessage && (
            <div className="rounded-lg border border-destructive/30 bg-destructive/10 px-4 py-3 text-sm text-destructive">
              {errorMessage}
            </div>
          )}

          {successMessage && (
            <div className="rounded-lg border border-primary/30 bg-primary/10 px-4 py-3 text-sm text-foreground">
              {successMessage}
            </div>
          )}
        </form>

        <p className="mt-8 text-center text-sm text-muted-foreground">
          Já possui acesso?{' '}
          <Link href="/login" className="text-primary hover:text-primary/80 font-medium transition-colors">
            Entrar
          </Link>
        </p>
      </div>
    </div>
  )
}
