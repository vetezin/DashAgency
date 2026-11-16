'use client'

import { DashboardLayout } from '@/components/dashboard/layout'
import { ContentCard } from '@/components/dashboard/cards'
import { EmptyState } from '@/components/dashboard/ui-states'

export default function RelatoriosPage() {
  return (
    <DashboardLayout title="Relatórios" subtitle="Análises e consolidações financeiras">
      <ContentCard title="Relatórios financeiros" subtitle="Sem dados simulados e sem consolidações inventadas.">
        <EmptyState
          title="Nenhum relatório disponível"
          descricao="Esta área será conectada aos filtros e agregações reais do backend."
        />
      </ContentCard>
    </DashboardLayout>
  )
}
