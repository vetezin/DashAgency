'use client'

import { useEffect, useState } from 'react'
import { DashboardLayout } from '@/components/dashboard/layout'
import { ContentCard } from '@/components/dashboard/cards'
import { Button } from '@/components/dashboard/buttons'
import { Input, Select, Textarea } from '@/components/dashboard/form-elements'
import { CompanySettingsForm } from '@/components/dashboard/company-settings-form'
import { PlatformAdministration, useContextoPlataforma } from '@/components/dashboard/platform-administration'

const settingsSections = [
  { id: 'empresa', label: 'Empresa', icon: 'building' },
  { id: 'usuario', label: 'Usuário', icon: 'user' },
  { id: 'notificacoes', label: 'Notificações', icon: 'bell' },
  { id: 'seguranca', label: 'Segurança', icon: 'lock' },
  { id: 'integracoes', label: 'Integrações', icon: 'plug' },
]

/** Secao global de administracao da plataforma: aparece apenas com privilegio de superadmin. */
const SECAO_PLATAFORMA = { id: 'plataforma', label: 'Administração da plataforma', icon: 'shield' }

function getIcon(icon: string) {
  switch (icon) {
    case 'building':
      return (
        <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
          <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M19 21V5a2 2 0 00-2-2H7a2 2 0 00-2 2v16m14 0h2m-2 0h-5m-9 0H3m2 0h5M9 7h1m-1 4h1m4-4h1m-1 4h1m-5 10v-5a1 1 0 011-1h2a1 1 0 011 1v5m-4 0h4" />
        </svg>
      )
    case 'user':
      return (
        <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
          <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M16 7a4 4 0 11-8 0 4 4 0 018 0zM12 14a7 7 0 00-7 7h14a7 7 0 00-7-7z" />
        </svg>
      )
    case 'bell':
      return (
        <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
          <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M15 17h5l-1.405-1.405A2.032 2.032 0 0118 14.158V11a6.002 6.002 0 00-4-5.659V5a2 2 0 10-4 0v.341C7.67 6.165 6 8.388 6 11v3.159c0 .538-.214 1.055-.595 1.436L4 17h5m6 0v1a3 3 0 11-6 0v-1m6 0H9" />
        </svg>
      )
    case 'lock':
      return (
        <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
          <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M12 15v2m-6 4h12a2 2 0 002-2v-6a2 2 0 00-2-2H6a2 2 0 00-2 2v6a2 2 0 002 2zm10-10V7a4 4 0 00-8 0v4h8z" />
        </svg>
      )
    case 'plug':
      return (
        <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
          <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M13.828 10.172a4 4 0 00-5.656 0l-4 4a4 4 0 105.656 5.656l1.102-1.101m-.758-4.899a4 4 0 005.656 0l4-4a4 4 0 00-5.656-5.656l-1.1 1.1" />
        </svg>
      )
    case 'shield':
      return (
        <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
          <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M12 3l7 3v5.25c0 4.28-2.87 7.99-7 8.75-4.13-.76-7-4.47-7-8.75V6l7-3z" />
        </svg>
      )
    default:
      return null
  }
}

function DisabledSaveButton({ label }: { label: string }) {
  return (
    <div className="flex justify-end pt-4">
      <Button disabled>{label}</Button>
    </div>
  )
}

export default function ConfiguracoesPage() {
  const [activeSection, setActiveSection] = useState('empresa')
  const contexto = useContextoPlataforma()
  const secoes = contexto.permitido ? [...settingsSections, SECAO_PLATAFORMA] : settingsSections

  useEffect(() => {
    // Perdeu o privilegio de plataforma: sai da secao global sem tocar nas demais.
    if (activeSection === 'plataforma' && !contexto.carregando && !contexto.permitido) {
      setActiveSection('empresa')
    }
  }, [activeSection, contexto.permitido, contexto.carregando])

  return (
    <DashboardLayout title="Configurações" subtitle="Gerencie os dados e preferências da sua empresa">
      <div className="flex flex-col lg:flex-row gap-6">
        <div className="lg:w-64 flex-shrink-0">
          <nav className="bg-card border border-border rounded-xl p-2">
            {secoes.map((section) => (
              <button
                key={section.id}
                onClick={() => { setActiveSection(section.id); contexto.recarregar() }}
                className={`w-full flex items-center gap-3 px-4 py-3 rounded-lg text-left transition-colors ${
                  activeSection === section.id
                    ? 'bg-secondary text-foreground'
                    : 'text-muted-foreground hover:bg-secondary/50 hover:text-foreground'
                }`}
              >
                {getIcon(section.icon)}
                <span className="font-medium text-sm">{section.label}</span>
              </button>
            ))}
          </nav>
        </div>

        <div className="flex-1 space-y-6">
          {activeSection === 'empresa' && (
            <ContentCard title="Dados da empresa" subtitle="Informações usadas em todo o sistema.">
              <CompanySettingsForm />
            </ContentCard>
          )}

          {activeSection === 'usuario' && (
            <ContentCard title="Perfil do usuário" subtitle="Aguardando dados reais do usuário autenticado.">
              <form className="space-y-4">
                <div className="flex items-center gap-6 mb-6">
                  <div className="w-20 h-20 rounded-full bg-secondary flex items-center justify-center">
                    <span className="text-2xl font-semibold text-foreground">--</span>
                  </div>
                  <div>
                    <Button variant="outline" size="sm" disabled>
                      Alterar foto
                    </Button>
                    <p className="text-xs text-muted-foreground mt-2">Disponível quando o perfil estiver conectado.</p>
                  </div>
                </div>
                <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                  <Input label="Nome completo" placeholder="Nome completo" disabled />
                  <Input label="E-mail" type="email" placeholder="email@empresa.com" disabled />
                </div>
                <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                  <Input label="Cargo" placeholder="Cargo do usuário" disabled />
                  <Input label="Telefone" placeholder="(11) 99999-9999" disabled />
                </div>
                <DisabledSaveButton label="Salvar alterações" />
              </form>
            </ContentCard>
          )}

          {activeSection === 'notificacoes' && (
            <ContentCard title="Preferências de notificação" subtitle="Estrutura visual pronta para futuras preferências.">
              <div className="space-y-4">
                {[
                  'Novo cliente cadastrado',
                  'Nova receita registrada',
                  'Prazo de projeto',
                  'Relatório semanal',
                ].map((label) => (
                  <div key={label} className="flex items-start justify-between p-4 bg-secondary/30 rounded-lg">
                    <div>
                      <p className="font-medium text-foreground text-sm">{label}</p>
                      <p className="text-xs text-muted-foreground">Configuração indisponível até a integração real.</p>
                    </div>
                    <label className="relative inline-flex items-center">
                      <input type="checkbox" className="sr-only peer" disabled />
                      <div className="w-11 h-6 bg-secondary rounded-full after:content-[''] after:absolute after:top-0.5 after:left-[2px] after:bg-foreground after:rounded-full after:h-5 after:w-5" />
                    </label>
                  </div>
                ))}
                <DisabledSaveButton label="Salvar preferências" />
              </div>
            </ContentCard>
          )}

          {activeSection === 'seguranca' && (
            <>
              <ContentCard title="Alterar senha" subtitle="Disponível quando o fluxo real de usuário estiver conectado.">
                <form className="space-y-4">
                  <Input label="Senha atual" type="password" placeholder="Digite sua senha atual" disabled />
                  <Input label="Nova senha" type="password" placeholder="Digite a nova senha" disabled />
                  <Input label="Confirmar nova senha" type="password" placeholder="Confirme a nova senha" disabled />
                  <DisabledSaveButton label="Alterar senha" />
                </form>
              </ContentCard>

              <ContentCard title="Autenticação de dois fatores" subtitle="Disponível em uma etapa posterior.">
                <div className="flex items-center justify-between p-4 bg-secondary/30 rounded-lg">
                  <div>
                    <p className="font-medium text-foreground">2FA via aplicativo</p>
                    <p className="text-sm text-muted-foreground">A configuração será habilitada quando esse fluxo existir.</p>
                  </div>
                  <Button variant="outline" disabled>
                    Configurar
                  </Button>
                </div>
              </ContentCard>

              <ContentCard title="Sessões ativas" subtitle="A lista aparecerá quando houver dados reais de sessão.">
                <div className="rounded-lg bg-secondary/30 p-4 text-sm text-muted-foreground">
                  Nenhuma sessão real está sendo exibida no momento.
                </div>
              </ContentCard>
            </>
          )}

          {activeSection === 'integracoes' && (
            <ContentCard title="Integrações" subtitle="Nenhuma integração real foi conectada nesta etapa.">
              <div className="rounded-lg bg-secondary/30 p-4 text-sm text-muted-foreground">
                Esta seção ficará disponível quando as integrações forem implementadas de verdade.
              </div>
            </ContentCard>
          )}

          {contexto.erro && (
            <div role="alert">
              <p>{contexto.erro}</p>
              <Button type="button" onClick={contexto.recarregar}>Tentar novamente</Button>
            </div>
          )}
          {activeSection === 'plataforma' && !contexto.negado && !contexto.erro && (
            <div hidden={!contexto.permitido}>
              <PlatformAdministration aoPerderPermissao={contexto.revogar} aoRevalidar={contexto.recarregar} apresentacaoAtiva={contexto.permitido} />
            </div>
          )}
        </div>
      </div>
    </DashboardLayout>
  )
}
