import { DashboardLayout } from '@/components/dashboard/layout'
import { FormularioDespesa } from '@/components/dashboard/expense-form'

export default function NovaDespesaPage() {
  return (
    <DashboardLayout title="Nova despesa" subtitle="Registre uma saída vinculada a um projeto">
      <FormularioDespesa />
    </DashboardLayout>
  )
}
