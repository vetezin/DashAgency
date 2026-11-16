'use client'

import { useParams } from 'next/navigation'

import { DashboardLayout } from '@/components/dashboard/layout'
import { FormularioDespesa } from '@/components/dashboard/expense-form'

export default function EditarDespesaPage() {
  const params = useParams<{ id: string }>()
  const idDespesa = Number(params.id)

  return (
    <DashboardLayout title="Editar despesa" subtitle="Atualize os dados desta parcela">
      {Number.isInteger(idDespesa) && idDespesa > 0 ? (
        <FormularioDespesa idDespesa={idDespesa} />
      ) : (
        <div role="alert" className="rounded-lg border border-destructive/30 bg-destructive/10 p-4 text-destructive">
          Despesa inválida.
        </div>
      )}
    </DashboardLayout>
  )
}
