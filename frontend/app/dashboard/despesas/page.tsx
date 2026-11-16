'use client'

import { LoadingState } from '@/components/dashboard/ui-states'

import { useBuscaDigitada, useListaPaginada } from '@/components/dashboard/use-lista-paginada'

import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { useRouter } from 'next/navigation'
import { Pencil, Trash2 } from 'lucide-react'

import { ApiError } from '@/lib/api'
import { listarCategoriasCompletos } from '@/lib/categories'
import { formatDateBr } from '@/lib/dates'
import {
  Expense,
  ExpenseStatus,
  deleteExpenseGroup,
  expenseStatusOptions,
  listExpenses,
  updateExpenseStatus,
} from '@/lib/expenses'
import { formatCurrency } from '@/lib/masks'
import { listProjectsCompletos } from '@/lib/projects'
import { Button } from '@/components/dashboard/buttons'
import { ContentCard, StatCard } from '@/components/dashboard/cards'
import { DataTable } from '@/components/dashboard/data-table'
import { FilterBar } from '@/components/dashboard/filters'
import { DashboardLayout } from '@/components/dashboard/layout'
import { ConfirmModal } from '@/components/dashboard/modal'

export default function DespesasPage() {
  const router = useRouter()
  const [isLoadingOptions, setIsLoadingOptions] = useState(true)
  const [optionsError, setOptionsError] = useState<string | null>(null)
  const [optionsRetry, setOptionsRetry] = useState(0)
  const [projectOptions, setProjectOptions] = useState<Array<{ value: string; label: string }>>([])
  const [categoryOptions, setCategoryOptions] = useState<Array<{ value: string; label: string }>>([])
  const [search, setSearch] = useState('')
  const [status, setStatus] = useState('todos')
  const [projectId, setProjectId] = useState('')
  const [categoryId, setCategoryId] = useState('')
  const [groupToDelete, setGroupToDelete] = useState<Expense | null>(null)
  const [isDeleting, setIsDeleting] = useState(false)

  useEffect(() => {
    let ativo = true
    setIsLoadingOptions(true)
    setOptionsError(null)
    Promise.allSettled([listProjectsCompletos('', 'todos'), listarCategoriasCompletos('', 'despesa', 'todos')])
      .then(([projects, categories]) => {
        if (!ativo) return
        if (projects.status === 'fulfilled') setProjectOptions(projects.value.map((project) => ({ value: String(project.id), label: project.nome })))
        if (categories.status === 'fulfilled') setCategoryOptions(categories.value.map((category) => ({ value: String(category.id), label: category.nome })))
        if (projects.status === 'rejected' || categories.status === 'rejected') setOptionsError('Não foi possível carregar todas as opções de filtro.')
      })
      .finally(() => { if (ativo) setIsLoadingOptions(false) })
    return () => { ativo = false }
  }, [optionsRetry])

  const busca = useBuscaDigitada(search)
  const { resultado, pagina, setPagina, isLoading, feedback, setFeedback, recarregar } = useListaPaginada<Expense>(
    (pagina) => listExpenses(busca, status, projectId, categoryId, pagina),
    JSON.stringify([busca, status, projectId, categoryId]),
  )
  const expenses = resultado.itens
  const consultaAtual = useRef(0)
  const recarregarAtual = useRef(recarregar)
  recarregarAtual.current = recarregar

  const totals = { total: resultado.totais?.total ?? 0, paid: resultado.totais?.pago ?? 0, pending: resultado.totais?.pendente ?? 0 }

  const handleStatusChange = async (expense: Expense, nextStatus: ExpenseStatus) => {
    const consulta = consultaAtual.current
    try {
      await updateExpenseStatus(expense.id, nextStatus)
      await recarregarAtual.current()
    } catch (error) {
      if (consulta === consultaAtual.current) {
        setFeedback(error instanceof ApiError ? error.message : 'Não foi possível alterar o status.')
      }
    }
  }

  const handleDeleteGroup = async () => {
    if (!groupToDelete) return
    setIsDeleting(true)
    try {
      await deleteExpenseGroup(groupToDelete.grupo_parcelamento_id)
      await recarregar()
      setGroupToDelete(null)
      setFeedback(null)
    } catch (error) {
      setFeedback(error instanceof ApiError ? error.message : 'Não foi possível excluir a despesa.')
      setGroupToDelete(null)
    } finally {
      setIsDeleting(false)
    }
  }

  const columns = [
    {
      key: 'descricao',
      label: 'Despesa',
      render: (expense: Expense) => (
        <div>
          <p className="font-medium">{expense.descricao}</p>
          <p className="text-xs text-muted-foreground">{expense.projeto_nome}</p>
          <p className="mt-1 text-xs font-medium text-primary">{expense.categoria_nome}</p>
        </div>
      ),
    },
    {
      key: 'installment',
      label: 'Parcela',
      render: (expense: Expense) => (
        <div>
          <p>{expense.numero_parcela}/{expense.quantidade_parcelas}</p>
          <p className="text-xs text-muted-foreground">Total: {formatCurrency(expense.valor_total)}</p>
        </div>
      ),
    },
    {
      key: 'valor',
      label: 'Valor',
      render: (expense: Expense) => <span className="font-medium text-destructive">{formatCurrency(expense.valor)}</span>,
    },
    {
      key: 'data_vencimento',
      label: 'Vencimento',
      render: (expense: Expense) => formatDateBr(expense.data_vencimento),
    },
    {
      key: 'status',
      label: 'Status',
      render: (expense: Expense) => (
        <select
          aria-label={`Status da parcela ${expense.numero_parcela} de ${expense.descricao}`}
          value={expense.status}
          onClick={(event) => event.stopPropagation()}
          onChange={(event) => void handleStatusChange(expense, event.target.value as ExpenseStatus)}
          className="rounded-lg border border-border bg-input px-2.5 py-2 text-sm text-foreground focus:outline-none focus:ring-2 focus:ring-ring"
        >
          {expenseStatusOptions.map((option) => (
            <option key={option.value} value={option.value}>{option.label}</option>
          ))}
        </select>
      ),
    },
    {
      key: 'actions',
      label: 'Ações',
      className: 'text-right',
      render: (expense: Expense) => (
        <div className="flex justify-end gap-2">
          <Button
            variant="ghost"
            size="sm"
            leadingIcon={<Pencil className="h-3.5 w-3.5" aria-hidden="true" />}
            onClick={(event) => {
              event.stopPropagation()
              router.push(`/dashboard/despesas/${expense.id}/editar`)
            }}
          >
            Editar
          </Button>
          <Button
            variant="destructiveSoft"
            size="sm"
            leadingIcon={<Trash2 className="h-3.5 w-3.5" aria-hidden="true" />}
            onClick={(event) => {
              event.stopPropagation()
              setGroupToDelete(expense)
            }}
          >
            Excluir
          </Button>
        </div>
      ),
    },
  ]

  return (
    <DashboardLayout title="Despesas" subtitle="Saídas financeiras da operação">
      <div className="mb-6 grid grid-cols-1 gap-4 sm:grid-cols-3">
        <StatCard isLoading={isLoading} title="Despesa total" value={formatCurrency(totals.total)} />
        <StatCard isLoading={isLoading} title="Pago" value={formatCurrency(totals.paid)} />
        <StatCard isLoading={isLoading} title="A pagar" value={formatCurrency(totals.pending)} />
      </div>

      <ContentCard
        title="Lançamentos de despesa"
        subtitle="Acompanhe cada parcela e seu vencimento."
        action={{ label: 'Nova despesa', onClick: () => router.push('/dashboard/despesas/novo') }}
      >
        {optionsError && <div role="alert" className="mb-4 text-sm text-destructive">{optionsError} <button type="button" className="underline" onClick={() => setOptionsRetry(value => value + 1)}>Tentar novamente</button></div>}
        <FilterBar
          searchValue={search}
          onSearchChange={setSearch}
          searchPlaceholder="Buscar por despesa ou projeto"
          filters={[
            {
              label: 'Projeto da despesa',
              isLoading: isLoadingOptions,
              value: projectId,
              onChange: setProjectId,
              options: [{ value: '', label: 'Todos os projetos' }, ...projectOptions],
            },
            {
              label: 'Categoria da despesa',
              isLoading: isLoadingOptions,
              value: categoryId,
              onChange: setCategoryId,
              options: [{ value: '', label: 'Todas as categorias' }, ...categoryOptions],
            },
            {
              label: 'Status da despesa',
              value: status,
              onChange: setStatus,
              options: [{ value: 'todos', label: 'Todos os status' }, ...expenseStatusOptions],
            },
          ]}
        />

        {feedback && (
          <div role="alert" className="mb-4 rounded-lg border border-destructive/30 bg-destructive/10 px-4 py-3 text-sm text-destructive">
            {feedback}
          </div>
        )}

        {isLoading ? (
          <LoadingState message="Carregando despesas..." />
        ) : (
          <DataTable
            paginacao={{ pagina, tamanho: resultado.size, totalItens: resultado.total_itens, totalPaginas: resultado.total_paginas, onPageChange: setPagina }}
            columns={columns}
            data={expenses}
            keyExtractor={(expense) => expense.id}
            onRowClick={(expense) => router.push(`/dashboard/despesas/${expense.id}/editar`)}
            emptyMessage={search || status !== 'todos' || projectId || categoryId ? 'Nenhuma despesa corresponde aos filtros.' : 'Nenhuma despesa cadastrada.'}
          />
        )}
      </ContentCard>

      <ConfirmModal
        isOpen={Boolean(groupToDelete)}
        onClose={() => setGroupToDelete(null)}
        onConfirm={() => void handleDeleteGroup()}
        title="Excluir despesa"
        message={
          groupToDelete?.quantidade_parcelas && groupToDelete.quantidade_parcelas > 1
            ? `Deseja excluir todas as ${groupToDelete.quantidade_parcelas} parcelas desta despesa?`
            : 'Deseja excluir esta despesa? Esta ação não pode ser desfeita.'
        }
        confirmLabel="Excluir"
        variant="danger"
        isLoading={isDeleting}
      />
    </DashboardLayout>
  )
}
