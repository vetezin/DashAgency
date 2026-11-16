import { DashboardLayout } from '@/components/dashboard/layout'
import { ProjectForm } from '@/components/dashboard/project-form'

export default function NovoProjetoPage() {
  return (
    <DashboardLayout title="Novo projeto" subtitle="Cadastre um projeto vinculado a um cliente">
      <ProjectForm />
    </DashboardLayout>
  )
}
