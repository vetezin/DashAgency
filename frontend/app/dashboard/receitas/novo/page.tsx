import { DashboardLayout } from '@/components/dashboard/layout'
import { FormularioReceita } from '@/components/dashboard/revenue-form'

export default function NovaReceitaPage() {
  return (
    <DashboardLayout title="Nova receita" subtitle="Registre uma entrada vinculada a um projeto">
      <FormularioReceita />
    </DashboardLayout>
  )
}
