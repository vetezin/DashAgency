'use client'

import { useParams } from 'next/navigation'

import { ClientForm } from '@/components/dashboard/client-form'
import { DashboardLayout } from '@/components/dashboard/layout'

export default function EditarClientePage() {
  const params = useParams<{ id: string }>()
  const clientId = Number(params.id)

  return (
    <DashboardLayout title="Editar cliente" subtitle="Atualize os dados e o status do cliente">
      {Number.isInteger(clientId) && clientId > 0 ? (
        <ClientForm clientId={clientId} />
      ) : (
        <div role="alert" className="rounded-lg border border-destructive/30 bg-destructive/10 p-4 text-destructive">
          Cliente inválido.
        </div>
      )}
    </DashboardLayout>
  )
}
