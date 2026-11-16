'use client'

import { useEffect, useState } from 'react'
import Link from 'next/link'
import { ArrowDownLeft, ArrowRight, ArrowUpRight, BarChart3, FolderKanban, Users, Wallet } from 'lucide-react'
import { CartesianGrid, Legend, Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { DashboardLayout } from '@/components/dashboard/layout'
import { ContentCard, StatCard } from '@/components/dashboard/cards'
import { EmptyState, ErrorState, LoadingState } from '@/components/dashboard/ui-states'
import { formatarData, formatarDecimal, obterResumoPainel, prepararSerie, type ResumoPainel } from '@/lib/dashboard'

const atalhos = [
  { title: 'Clientes', href: '/dashboard/clientes', icon: Users },
  { title: 'Projetos', href: '/dashboard/projetos', icon: FolderKanban },
  { title: 'Receitas', href: '/dashboard/receitas', icon: ArrowUpRight },
  { title: 'Despesas', href: '/dashboard/despesas', icon: ArrowDownLeft },
]

export default function DashboardPage() {
  const [resumo, setResumo] = useState<ResumoPainel | null>(null)
  const [carregando, setCarregando] = useState(true)
  const [erro, setErro] = useState(false)
  const [tentativa, setTentativa] = useState(0)

  useEffect(() => {
    const controller = new AbortController()
    setCarregando(true)
    setErro(false)
    setResumo(null)
    obterResumoPainel(controller.signal)
      .then((dados) => { if (!controller.signal.aborted) setResumo(dados) })
      .catch(() => { if (!controller.signal.aborted) setErro(true) })
      .finally(() => { if (!controller.signal.aborted) setCarregando(false) })
    return () => controller.abort()
  }, [tentativa])

  const moeda = (valor: string | undefined) => valor === undefined ? '—' : `R$ ${formatarDecimal(valor)}`
  const periodo = resumo ? `${formatarData(resumo.inicio)} a ${formatarData(resumo.fim)}` : 'Do dia 1 do mês atual até hoje'
  const indicador = { value: erro ? 'Resumo indisponível' : 'Acumulado por vencimento', type: 'neutral' as const }
  const serie = resumo ? prepararSerie(resumo.serie_diaria) : []
  const vazio = resumo !== null && /^0(?:\.0+)?$/.test(resumo.total_receitas) && /^0(?:\.0+)?$/.test(resumo.total_despesas)

  return (
    <DashboardLayout title="Visão geral" subtitle="Finanças e operação da sua agência">
      <div className="space-y-6">
        <section className="flex flex-col justify-between gap-5 rounded-2xl border border-primary/15 bg-accent p-6 md:flex-row md:items-center md:p-8">
          <div className="max-w-xl">
            <p className="text-xs font-semibold uppercase tracking-widest text-primary">Seu espaço de gestão</p>
            <h2 className="mt-2 text-2xl font-semibold text-foreground">Uma visão clara. Uma rotina organizada.</h2>
            <p className="mt-2 text-sm leading-6 text-muted-foreground">{periodo}. Valores por vencimento; não representam datas efetivas de caixa. Lucro e margem refletem os lançamentos cadastrados, não o resultado contábil.</p>
          </div>
          <Link href="/dashboard/receitas/novo" className="inline-flex shrink-0 items-center justify-center gap-2 self-start rounded-xl bg-primary px-4 py-3 text-sm font-medium text-white shadow-sm transition-colors hover:bg-primary/90 md:self-auto">
            Registrar receita <ArrowUpRight className="h-4 w-4" aria-hidden="true" />
          </Link>
        </section>

        <section aria-label="Resumo financeiro" aria-busy={carregando} className="grid grid-cols-1 gap-4 sm:grid-cols-2 2xl:grid-cols-4">
          <StatCard title="Receita mensal" value={moeda(resumo?.total_receitas)} isLoading={carregando} icon={<ArrowUpRight className="h-5 w-5 text-primary" aria-hidden="true" />} change={indicador} />
          <StatCard title="Despesas mensais" value={moeda(resumo?.total_despesas)} isLoading={carregando} icon={<ArrowDownLeft className="h-5 w-5 text-primary" aria-hidden="true" />} change={indicador} />
          <StatCard title="Lucro líquido" value={moeda(resumo?.lucro_total)} isLoading={carregando} icon={<Wallet className="h-5 w-5 text-primary" aria-hidden="true" />} change={indicador} />
          <StatCard title="Margem de lucro" value={resumo?.margem_lucro != null ? `${formatarDecimal(resumo.margem_lucro)}%` : '—'} isLoading={carregando} icon={<BarChart3 className="h-5 w-5 text-primary" aria-hidden="true" />} change={{ ...indicador, value: resumo?.margem_lucro === null ? 'Sem receita no período' : indicador.value }} />
        </section>

        <nav aria-label="Acesso rápido" className="flex flex-wrap items-center gap-2 rounded-2xl border border-border bg-card p-3">
          <span className="px-2 text-sm font-semibold">Acesso rápido</span>
          {atalhos.map(({ title, href, icon: Icon }) => (
            <Link key={href} href={href} className="inline-flex items-center gap-2 rounded-xl px-3 py-2 text-sm font-medium transition-colors hover:bg-accent focus-visible:outline focus-visible:outline-2 focus-visible:outline-primary">
              <Icon className="h-4 w-4 text-primary" aria-hidden="true" />{title}<ArrowRight className="h-3 w-3 text-muted-foreground" aria-hidden="true" />
            </Link>
          ))}
        </nav>

        <ContentCard title="Movimentações financeiras" subtitle={`Receitas e despesas acumuladas por vencimento · ${periodo}`}>
          <div className="min-h-[382px]">
          {carregando ? <LoadingState message="Carregando resumo financeiro" /> : erro ? (
            <div role="alert"><ErrorState title="Resumo financeiro indisponível" message="Não foi possível carregar os lançamentos. Tente novamente." onRetry={() => setTentativa((valor) => valor + 1)} /></div>
          ) : vazio ? (
            <EmptyState icon={<Wallet className="h-7 w-7 text-primary" aria-hidden="true" />} title="Nenhum lançamento no período" descricao="Não há receitas ou despesas não canceladas com vencimento entre o início do mês e hoje. Consulte ou cadastre seus lançamentos." />
          ) : resumo ? (
            <>
              <div className="dashboard-data-enter h-80 min-w-0" aria-label="Gráfico de receitas e despesas acumuladas por dia">
                <ResponsiveContainer width="100%" height="100%">
                  <LineChart data={serie} accessibilityLayer margin={{ top: 12, right: 16, left: 0, bottom: 8 }}>
                    <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="var(--border)" />
                    <XAxis dataKey="data" tickFormatter={(data: string) => data.slice(8)} minTickGap={20} />
                    <YAxis width={75} tickFormatter={(valor: number) => new Intl.NumberFormat('pt-BR', { notation: 'compact', maximumFractionDigits: 1 }).format(valor)} />
                    <Tooltip content={({ active, payload }) => {
                      const ponto = payload?.[0]?.payload as (typeof serie)[number] | undefined
                      return active && ponto ? <div className="rounded-xl border border-border bg-card p-3 text-sm shadow-md"><p className="mb-2 font-semibold">{formatarData(ponto.data)}</p><p>Receitas: {moeda(ponto.receitas)}</p><p>Despesas: {moeda(ponto.despesas)}</p></div> : null
                    }} />
                    <Legend />
                    <Line name="Receitas" type="linear" dataKey="receitasCoordenada" stroke="var(--primary)" strokeWidth={2.5} dot={serie.length === 1} isAnimationActive={false} />
                    <Line name="Despesas" type="linear" dataKey="despesasCoordenada" stroke="var(--destructive)" strokeDasharray="5 3" strokeWidth={2.5} dot={serie.length === 1} isAnimationActive={false} />
                  </LineChart>
                </ResponsiveContainer>
              </div>
              <details className="mt-4 rounded-xl border border-border p-3">
                <summary className="cursor-pointer text-sm font-medium">Ver valores diários acumulados</summary>
                <div className="mt-3 overflow-x-auto"><table className="w-full text-left text-sm"><caption className="sr-only">Acumulado por vencimento de {periodo}</caption><thead><tr><th scope="col" className="p-2">Data</th><th scope="col" className="p-2">Receitas</th><th scope="col" className="p-2">Despesas</th></tr></thead><tbody>{resumo.serie_diaria.map((ponto) => <tr key={ponto.data} className="border-t border-border"><th scope="row" className="p-2 font-normal">{formatarData(ponto.data)}</th><td className="p-2 tabular-nums">{moeda(ponto.receitas)}</td><td className="p-2 tabular-nums">{moeda(ponto.despesas)}</td></tr>)}</tbody></table></div>
              </details>
            </>
          ) : null}
          </div>
          <div className="mt-5 flex flex-wrap gap-3">
            <Link href="/dashboard/receitas" className="inline-flex items-center gap-2 rounded-lg border border-border px-4 py-2.5 text-sm font-medium transition-colors hover:bg-secondary">Ver receitas <ArrowRight className="h-4 w-4" aria-hidden="true" /></Link>
            <Link href="/dashboard/despesas" className="inline-flex items-center gap-2 rounded-lg border border-border px-4 py-2.5 text-sm font-medium transition-colors hover:bg-secondary">Ver despesas <ArrowRight className="h-4 w-4" aria-hidden="true" /></Link>
          </div>
        </ContentCard>
      </div>
    </DashboardLayout>
  )
}
