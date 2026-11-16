'use client'

import { useParams } from 'next/navigation'

import { DashboardLayout } from '@/components/dashboard/layout'
import { FormularioReceita } from '@/components/dashboard/revenue-form'

export default function EditarReceitaPage() {
  const params = useParams<{ id: string }>()
  const idReceita = Number(params.id)

  return (
    <DashboardLayout title="Editar receita" subtitle="Atualize os dados desta parcela">
      {Number.isInteger(idReceita) && idReceita > 0 ? (
        <FormularioReceita idReceita={idReceita} />
      ) : (
        <div role="alert" className="rounded-lg border border-destructive/30 bg-destructive/10 p-4 text-destructive">
          Receita inválida.
        </div>
      )}
    </DashboardLayout>
  )
}
