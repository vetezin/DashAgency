'use client'

import { type ReactNode, useCallback, useEffect, useRef, useState } from 'react'
import { useRouter } from 'next/navigation'

import { ContentCard } from '@/components/dashboard/cards'
import { Button } from '@/components/dashboard/buttons'
import { Input, Select } from '@/components/dashboard/form-elements'
import { ApiError, apiRequest } from '@/lib/api'
import { type UsuarioContexto, temPermissaoPlataforma } from '@/lib/auth-types'
import { type Pagina, paginaValida } from '@/lib/pagination'
import {
  type StatusAssinatura,
  type StatusEmpresa,
  classificarErro,
  deslocamentoLocal,
  podeVerAdministracao,
  DESLOCAMENTOS,
} from '@/lib/platform-administration'

import { PlatformAudit } from './platform-audit'
import { PlatformCompanies } from './platform-companies'
import { PlatformSubscriptions } from './platform-subscriptions'

export type PropsPlataforma = { aoPerderPermissao?: () => void }

export function encerrarSessao(router: { replace: (url: string) => void }) {
  try {
    localStorage.removeItem('auth_token')
    localStorage.removeItem('auth_user')
  } catch {
    // Sessao pode nao existir neste ambiente.
  }
  router.replace('/login')
}

export type ContextoPlataforma = {
  usuario: UsuarioContexto | null
  carregando: boolean
  negado: boolean
  erro: string | null
  permitido: boolean
  revogar: () => void
  recarregar: () => void
}

export function useContextoPlataforma(): ContextoPlataforma {
  const router = useRouter()
  const routerRef = useRef(router)
  routerRef.current = router
  const [usuario, setUsuario] = useState<UsuarioContexto | null>(null)
  const [carregando, setCarregando] = useState(true)
  const [negado, setNegado] = useState(false)
  const [revisao, setRevisao] = useState(0)
  const [erro, setErro] = useState<string | null>(null)
  const consulta = useRef(0)
  const recarregar = useCallback(() => {
    consulta.current++
    setCarregando(true)
    setUsuario(null)
    setErro(null)
    setRevisao((valor) => valor + 1)
  }, [])
  const revogar = useCallback(() => { setNegado(true); recarregar() }, [recarregar])

  useEffect(() => {
    window.addEventListener('focus', recarregar)
    return () => window.removeEventListener('focus', recarregar)
  }, [recarregar])

  useEffect(() => {
    let ativo = true
    const atual = ++consulta.current
    setCarregando(true)
    apiRequest<UsuarioContexto>('/autenticacao/usuario-atual').then((dados) => {
      if (!ativo || atual !== consulta.current) return
      setUsuario(dados)
      setErro(null)
      setNegado(!temPermissaoPlataforma(dados))
      setCarregando(false)
    }).catch((error) => {
      if (!ativo || atual !== consulta.current) return
      if (classificarErro(error) === 'sessao') {
        encerrarSessao(routerRef.current)
        return
      }
      setUsuario(null)
      setNegado(classificarErro(error) === 'permissao')
      setErro(classificarErro(error) === 'permissao' ? null : 'Não foi possível verificar a permissão de plataforma.')
      setCarregando(false)
    })
    return () => { ativo = false; consulta.current++ }
  }, [revisao])

  const permitido = !erro && podeVerAdministracao({ usuario, carregando, negado })

  return { usuario, carregando, negado, erro, permitido, revogar, recarregar }
}

export type ListagemPlataforma<T> = {
  itens: T[]
  pagina: number
  totalPaginas: number
  totalItens: number
  tamanho: number
  carregando: boolean
  erro: string | null
  recarregar: () => void
  irPara: (pagina: number) => void
}

export function useListagemPlataforma<T>(
  carregar: (pagina: number) => Promise<Pagina<T>>,
  filtros: string,
  aoPerderPermissao?: () => void,
  habilitada = true,
): ListagemPlataforma<T> {
  const router = useRouter()
  const routerRef = useRef(router)
  routerRef.current = router
  const [pagina, setPagina] = useState(1)
  const [resultado, setResultado] = useState<Pagina<T>>({ itens: [], page: 1, size: 20, total_itens: 0, total_paginas: 0 })
  const [carregando, setCarregando] = useState(true)
  const [erro, setErro] = useState<string | null>(null)
  const [revisao, setRevisao] = useState(0)
  const consulta = useRef(0)
  const anteriores = useRef(filtros)
  const carregarRef = useRef(carregar)
  const permissaoRef = useRef(aoPerderPermissao)
  carregarRef.current = carregar
  permissaoRef.current = aoPerderPermissao

  useEffect(() => {
    const atual = ++consulta.current
    if (!habilitada) { setCarregando(false); setErro(null); return }
    const mudou = anteriores.current !== filtros
    anteriores.current = filtros
    const solicitada = mudou ? 1 : pagina
    if (mudou && pagina !== 1) { setPagina(1); return }
    let ativo = true
    setCarregando(true)
    carregarRef.current(solicitada).then((dados) => {
      if (!ativo || atual !== consulta.current) return
      const correta = paginaValida(solicitada, dados.total_paginas)
      if (correta !== solicitada) { setPagina(correta); return }
      setResultado(dados)
      setErro(null)
      setCarregando(false)
    }).catch((error) => {
      if (!ativo || atual !== consulta.current) return
      const tipo = classificarErro(error)
      if (tipo === 'sessao') {
        encerrarSessao(routerRef.current)
        return
      }
      if (tipo === 'permissao') {
        permissaoRef.current?.()
        setCarregando(false)
        return
      }
      setErro(error instanceof ApiError ? error.message : 'Não foi possível carregar a listagem.')
      setCarregando(false)
    })
    return () => { ativo = false; consulta.current++ }
  }, [pagina, filtros, revisao, habilitada])

  const recarregar = useCallback(() => setRevisao((valor) => valor + 1), [])
  const irPara = useCallback((nova: number) => setPagina(nova), [])

  return {
    itens: habilitada ? resultado.itens : [],
    pagina,
    totalPaginas: resultado.total_paginas,
    totalItens: resultado.total_itens,
    tamanho: resultado.size,
    carregando,
    erro,
    recarregar,
    irPara,
  }
}

export function CampoInstante({
  id,
  label,
  valor,
  deslocamento,
  aoMudar,
}: {
  id: string
  label: string
  valor: string
  deslocamento: string
  aoMudar: (valor: string, deslocamento: string) => void
}) {
  const opcoes = DESLOCAMENTOS.includes(deslocamento) ? DESLOCAMENTOS : [...DESLOCAMENTOS, deslocamento]
  return (
    <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
      <Input
        id={id}
        label={label}
        type="datetime-local"
        value={valor}
        onChange={(event) => aoMudar(event.target.value, deslocamento)}
      />
      <Select
        id={`${id}-fuso`}
        label="Fuso horário"
        value={deslocamento}
        options={opcoes.map((item) => ({ value: item, label: item === '00:00' ? '00:00 (UTC)' : item }))}
        onChange={(event) => aoMudar(valor, event.target.value)}
      />
    </div>
  )
}

const ESTILO_EMPRESA: Record<StatusEmpresa, string> = {
  ativo: 'bg-success/10 text-success',
  inativo: 'bg-muted text-muted-foreground',
  bloqueado: 'bg-destructive/10 text-destructive',
}

const ESTILO_ASSINATURA: Record<StatusAssinatura, string> = {
  pendente: 'bg-warning/10 text-warning',
  ativo: 'bg-success/10 text-success',
  expirado: 'bg-destructive/10 text-destructive',
  cancelado: 'bg-muted text-muted-foreground',
  avaliacao: 'bg-info/10 text-info',
  suspenso: 'bg-warning/10 text-warning',
}

function Etiqueta({ estilo, children }: { estilo: string; children: ReactNode }) {
  return (
    <span className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-medium ${estilo}`}>
      {children}
    </span>
  )
}

export function BadgeStatusEmpresa({ status }: { status: StatusEmpresa }) {
  return <Etiqueta estilo={ESTILO_EMPRESA[status] ?? ESTILO_EMPRESA.inativo}>{status}</Etiqueta>
}

export function BadgeStatusAssinatura({ status }: { status: StatusAssinatura }) {
  return <Etiqueta estilo={ESTILO_ASSINATURA[status] ?? ESTILO_ASSINATURA.cancelado}>{status}</Etiqueta>
}

export function BadgeAcesso({ permitido }: { permitido: boolean }) {
  return (
    <Etiqueta estilo={permitido ? 'bg-success/10 text-success' : 'bg-destructive/10 text-destructive'}>
      {permitido ? 'Liberado' : 'Bloqueado'}
    </Etiqueta>
  )
}

const SUBSECOES = [
  { id: 'empresas', label: 'Empresas' },
  { id: 'assinaturas', label: 'Assinaturas' },
  { id: 'auditoria', label: 'Auditoria' },
] as const

export function PlatformAdministration({ aoPerderPermissao, aoRevalidar, apresentacaoAtiva = true }: PropsPlataforma & { aoRevalidar?: () => void; apresentacaoAtiva?: boolean }) {
  const [secao, setSecao] = useState<(typeof SUBSECOES)[number]['id']>('empresas')

  return (
    <ContentCard
      title="Administração da plataforma"
      subtitle="Empresas, assinaturas e auditoria globais. Nenhum dado financeiro entre empresas."
    >
      <div role="tablist" aria-label="Subseções da administração da plataforma" className="mb-4 flex flex-wrap gap-2">
        {SUBSECOES.map((item) => (
          <Button
            key={item.id}
            type="button"
            role="tab"
            id={`aba-${item.id}`}
            aria-selected={secao === item.id}
            aria-controls={`painel-${item.id}`}
            variant={secao === item.id ? 'primary' : 'outline'}
            size="sm"
            onClick={() => { setSecao(item.id); aoRevalidar?.() }}
          >
            {item.label}
          </Button>
        ))}
      </div>
      <div role="tabpanel" id={`painel-${secao}`} aria-labelledby={`aba-${secao}`}>
        {secao === 'empresas' && <PlatformCompanies aoPerderPermissao={aoPerderPermissao} />}
        {secao === 'assinaturas' && <PlatformSubscriptions aoPerderPermissao={aoPerderPermissao} apresentacaoAtiva={apresentacaoAtiva} />}
        {secao === 'auditoria' && <PlatformAudit aoPerderPermissao={aoPerderPermissao} />}
      </div>
    </ContentCard>
  )
}

export { deslocamentoLocal }
