'use client'

import Link from 'next/link'

export default function HomePage() {
  return (
    <div className="min-h-screen bg-background px-6 py-10 lg:px-10">
      <div className="mx-auto grid w-full max-w-6xl gap-10 lg:min-h-[calc(100vh-5rem)] lg:grid-cols-[0.95fr_1.05fr] lg:items-center">
        <section className="max-w-xl">
          <div className="flex items-center gap-3">
            <div className="flex h-11 w-11 items-center justify-center rounded-2xl bg-primary">
              <span className="text-sm font-bold text-primary-foreground">FA</span>
            </div>
            <span className="text-xl font-semibold text-foreground">FinAgency</span>
          </div>

          <h1 className="mt-8 text-4xl font-semibold tracking-tight text-foreground sm:text-5xl">
            Bem-vindo ao FinAgency
          </h1>
          <p className="mt-5 text-base leading-7 text-muted-foreground sm:text-lg">
            Controle receitas, despesas, clientes e campanhas da sua agência em um só lugar.
          </p>

          <div className="mt-8 flex flex-col gap-3 sm:flex-row">
            <Link
              href="/login"
              className="inline-flex items-center justify-center rounded-xl bg-primary px-6 py-3 text-sm font-medium text-primary-foreground transition-colors hover:bg-primary/90"
            >
              Entrar na minha conta
            </Link>
            <Link
              href="/cadastro"
              className="inline-flex items-center justify-center rounded-xl border border-border bg-card px-6 py-3 text-sm font-medium text-foreground transition-colors hover:bg-secondary"
            >
              Criar nova conta
            </Link>
          </div>

          <p className="mt-4 text-sm text-muted-foreground">
            Você poderá escolher um plano durante o cadastro.
          </p>
        </section>

        <aside className="relative">
          <div className="absolute -left-6 top-10 h-40 w-40 rounded-full bg-primary/10 blur-3xl" />
          <div className="absolute right-0 top-0 h-32 w-32 rounded-full bg-info/10 blur-3xl" />

          <div className="relative overflow-hidden rounded-[2rem] border border-border bg-card shadow-2xl">
            <div className="border-b border-border px-6 py-4">
              <div className="flex items-center justify-between">
                <div>
                  <p className="text-sm font-medium text-foreground">Dashboard Financeiro</p>
                  <p className="text-xs text-muted-foreground">Visão geral da operação</p>
                </div>
                <span className="rounded-full bg-primary/10 px-3 py-1 text-xs font-medium text-primary">
                  Preview
                </span>
              </div>
            </div>

            <div className="space-y-6 p-6">
              <div className="grid gap-4 sm:grid-cols-3">
                {[
                  ['Receitas', 'R$ 48.200'],
                  ['Despesas', 'R$ 17.450'],
                  ['Lucro', 'R$ 30.750'],
                ].map(([label, value]) => (
                  <div key={label} className="rounded-2xl border border-border bg-background p-4">
                    <p className="text-xs text-muted-foreground">{label}</p>
                    <p className="mt-2 text-lg font-semibold text-foreground">{value}</p>
                  </div>
                ))}
              </div>

              <div className="grid gap-6 lg:grid-cols-[1.1fr_0.9fr]">
                <div className="rounded-2xl border border-border bg-background p-5">
                  <div className="flex items-center justify-between">
                    <p className="text-sm font-medium text-foreground">Receita por cliente</p>
                    <p className="text-xs text-muted-foreground">Mês atual</p>
                  </div>
                  <div className="mt-5 space-y-4">
                    {[
                      ['Cliente Alpha', '78%'],
                      ['Cliente Beta', '52%'],
                      ['Cliente Gama', '31%'],
                    ].map(([label, width]) => (
                      <div key={label}>
                        <div className="mb-2 flex items-center justify-between text-sm">
                          <span className="text-muted-foreground">{label}</span>
                          <span className="font-medium text-foreground">{width}</span>
                        </div>
                        <div className="h-2 rounded-full bg-secondary">
                          <div className="h-2 rounded-full bg-primary" style={{ width }} />
                        </div>
                      </div>
                    ))}
                  </div>
                </div>

                <div className="rounded-2xl border border-border bg-background p-5">
                  <p className="text-sm font-medium text-foreground">Projetos em destaque</p>
                  <div className="mt-5 space-y-3">
                    {[
                      ['Campanha de Lançamento', 'Em andamento'],
                      ['Retenção de Clientes', 'Planejamento'],
                      ['Mídia Paga Regional', 'Concluido'],
                    ].map(([title, status]) => (
                      <div key={title} className="rounded-xl border border-border px-4 py-3">
                        <p className="text-sm font-medium text-foreground">{title}</p>
                        <p className="mt-1 text-xs text-muted-foreground">{status}</p>
                      </div>
                    ))}
                  </div>
                </div>
              </div>
            </div>
          </div>
        </aside>
      </div>
    </div>
  )
}
