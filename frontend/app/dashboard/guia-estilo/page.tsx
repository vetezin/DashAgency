'use client'

import { DashboardLayout } from '@/components/dashboard/layout'
import { ContentCard, StatCard } from '@/components/dashboard/cards'
import { Button, IconButton } from '@/components/dashboard/buttons'
import { Input, Select, Textarea } from '@/components/dashboard/form-elements'
import { DataTable, StatusBadge } from '@/components/dashboard/data-table'
import { Plus, Save, Trash2 } from 'lucide-react'

export default function GuiaEstiloPage() {
  return (
    <DashboardLayout title="Guia de estilo" subtitle="Referência visual dos componentes sem dados de negócio">
      <ContentCard title="Paleta de cores" subtitle="Cores utilizadas no sistema">
        <div className="grid grid-cols-2 sm:grid-cols-4 lg:grid-cols-6 gap-4">
          {[
            ['Background', 'bg-background border border-border'],
            ['Foreground', 'bg-foreground'],
            ['Primary', 'bg-primary'],
            ['Secondary', 'bg-secondary'],
            ['Card', 'bg-card border border-border'],
            ['Border', 'bg-border'],
          ].map(([label, classes]) => (
            <div key={label} className="space-y-2">
              <div className={`h-16 rounded-lg ${classes}`} />
              <p className="text-xs font-medium text-foreground">{label}</p>
            </div>
          ))}
        </div>
      </ContentCard>

      <div className="mt-6">
        <ContentCard title="Botões" subtitle="Hierarquia padrão para ações do sistema">
          <div className="flex flex-wrap items-center gap-3">
            <Button variant="primary" leadingIcon={<Plus className="h-4 w-4" />}>Cadastrar</Button>
            <Button variant="primary" leadingIcon={<Save className="h-4 w-4" />}>Salvar</Button>
            <Button variant="outline">Cancelar</Button>
            <Button variant="ghost">Editar</Button>
            <Button variant="destructiveSoft" leadingIcon={<Trash2 className="h-4 w-4" />}>Excluir</Button>
            <Button variant="destructive" leadingIcon={<Trash2 className="h-4 w-4" />}>Confirmar exclusão</Button>
            <IconButton>
              <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M12 5v.01M12 12v.01M12 19v.01M12 6a1 1 0 110-2 1 1 0 010 2zm0 7a1 1 0 110-2 1 1 0 010 2zm0 7a1 1 0 110-2 1 1 0 010 2z" />
              </svg>
            </IconButton>
          </div>
        </ContentCard>
      </div>

      <div className="mt-6">
        <ContentCard title="Cards" subtitle="Exemplos estruturais sem indicadores reais">
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
            <StatCard title="Indicador primário" value="--" change={{ value: 'Exemplo visual', type: 'neutral' }} />
            <StatCard title="Indicador secundário" value="--" change={{ value: 'Exemplo visual', type: 'neutral' }} />
          </div>
        </ContentCard>
      </div>

      <div className="mt-6">
        <ContentCard title="Formulários" subtitle="Campos base utilizados no sistema">
          <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
            <div className="space-y-4">
              <Input label="Input padrão" placeholder="Digite algo..." />
              <Input label="Com erro" placeholder="Digite algo..." error="Este campo é obrigatório" />
              <Input label="Desabilitado" placeholder="Não editável" disabled />
            </div>
            <div className="space-y-4">
              <Select
                label="Select"
                options={[
                  { value: '', label: 'Selecione uma opção' },
                  { value: '1', label: 'Opção 1' },
                  { value: '2', label: 'Opção 2' },
                ]}
              />
              <Textarea label="Textarea" placeholder="Digite um texto mais longo..." rows={3} />
            </div>
          </div>
        </ContentCard>
      </div>

      <div className="mt-6">
        <ContentCard title="Tabela" subtitle="Exemplo estrutural de listagem">
          <DataTable
            columns={[
              { key: 'nome', label: 'Nome' },
              { key: 'email', label: 'Email' },
              {
                key: 'status',
                label: 'Status',
                render: (item) => (
                  <StatusBadge
                    status={item.status as 'ativo' | 'pendente' | 'inativo'}
                    label={item.statusLabel}
                  />
                ),
              },
            ]}
            data={[
              { id: 1, nome: 'Item A', email: 'item-a@exemplo.com', status: 'ativo', statusLabel: 'Ativo' },
              { id: 2, nome: 'Item B', email: 'item-b@exemplo.com', status: 'pendente', statusLabel: 'Pendente' },
              { id: 3, nome: 'Item C', email: 'item-c@exemplo.com', status: 'inativo', statusLabel: 'Inativo' },
            ]}
            keyExtractor={(item) => item.id}
          />
        </ContentCard>
      </div>
    </DashboardLayout>
  )
}
