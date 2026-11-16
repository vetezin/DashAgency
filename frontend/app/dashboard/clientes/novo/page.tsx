import { DashboardLayout } from '@/components/dashboard/layout'
import { ClientForm } from '@/components/dashboard/client-form'

export default function NovoClientePage() {
  return (
    <DashboardLayout title="Novo cliente" subtitle="Cadastre um cliente vinculado a sua empresa">
      <ClientForm />
    </DashboardLayout>
  )
}
