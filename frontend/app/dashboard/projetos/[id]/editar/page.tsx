'use client'

import { useParams } from 'next/navigation'

import { DashboardLayout } from '@/components/dashboard/layout'
import { ProjectForm } from '@/components/dashboard/project-form'

export default function EditarProjetoPage() {
  const params = useParams<{ id: string }>()
  const projectId = Number(params.id)

  return (
    <DashboardLayout title="Editar projeto" subtitle="Atualize os dados financeiros e operacionais">
      {Number.isInteger(projectId) && projectId > 0 ? (
        <ProjectForm projectId={projectId} />
      ) : (
        <div role="alert" className="rounded-lg border border-destructive/30 bg-destructive/10 p-4 text-destructive">
          Projeto inválido.
        </div>
      )}
    </DashboardLayout>
  )
}
