'use client'

import { LoadingState } from '@/components/dashboard/ui-states'

import { useBuscaDigitada, useListaPaginada } from '@/components/dashboard/use-lista-paginada'

import { useCallback, useEffect, useRef, useState } from 'react'
import { Pencil, Power, PowerOff, Trash2 } from 'lucide-react'

import { ApiError } from '@/lib/api'
import {
  Categoria,
  DadosCategoria,
  TipoCategoria,
  criarCategoria,
  excluirCategoria,
  listarCategorias,
  atualizarCategoria,
  atualizarStatusCategoria,
} from '@/lib/categories'
import { formatCurrency } from '@/lib/masks'
import { Button } from '@/components/dashboard/buttons'
import { ContentCard } from '@/components/dashboard/cards'
import { DataTable, StatusBadge } from '@/components/dashboard/data-table'
import { FilterBar } from '@/components/dashboard/filters'
import { Input, Select } from '@/components/dashboard/form-elements'
import { ValidatedForm } from '@/components/dashboard/validated-form'
import { DashboardLayout } from '@/components/dashboard/layout'
import { ConfirmModal, Modal } from '@/components/dashboard/modal'

type CategoryForm = {
  nome: string
  tipo: TipoCategoria
  isActive: boolean
}

const emptyForm: CategoryForm = {
  nome: '',
  tipo: 'receita',
  isActive: true,
}

export default function CategoriasPage() {
  const [search, setSearch] = useState('')
  const [type, setType] = useState('todos')
  const [status, setStatus] = useState('todos')
  const [isSaving, setIsSaving] = useState(false)
  const [formError, setFormError] = useState<string | null>(null)
  const [editingCategory, setEditingCategory] = useState<Categoria | null>(null)
  const [categoryToDelete, setCategoryToDelete] = useState<Categoria | null>(null)
  const [isFormOpen, setIsFormOpen] = useState(false)
  const [form, setForm] = useState<CategoryForm>(emptyForm)

  const busca = useBuscaDigitada(search)
  const { resultado, pagina, setPagina, isLoading, feedback, setFeedback, recarregar } = useListaPaginada<Categoria>(
    (pagina) => listarCategorias(busca, type, status, pagina),
    JSON.stringify([busca, type, status]),
  )
  const categories = resultado.itens
  const consultaAtual = useRef(0)
  const recarregarAtual = useRef(recarregar)
  recarregarAtual.current = recarregar

  const openCreate = () => {
    setEditingCategory(null)
    setForm({
      ...emptyForm,
      tipo: type === 'despesa' ? 'despesa' : 'receita',
    })
    setFormError(null)
    setIsFormOpen(true)
  }

  const openEdit = (category: Categoria) => {
    setEditingCategory(category)
    setForm({
      nome: category.nome,
      tipo: category.tipo,
      isActive: category.ativo,
    })
    setFormError(null)
    setIsFormOpen(true)
  }

  const handleSubmit = async () => {
    if (form.nome.trim().length < 2) {
      setFormError('Informe um nome com pelo menos 2 caracteres.')
      return
    }

    const payload: DadosCategoria = {
      nome: form.nome.trim(),
      tipo: form.tipo,
      ativo: form.isActive,
    }
    setIsSaving(true)
    try {
      if (editingCategory) {
        await atualizarCategoria(editingCategory.id, payload)
      } else {
        await criarCategoria(payload)
      }
      setIsFormOpen(false)
      setEditingCategory(null)
      setFeedback(null)
      await recarregarAtual.current()
    } catch (error) {
      setFormError(error instanceof ApiError ? error.message : 'Não foi possível salvar a categoria.')
    } finally {
      setIsSaving(false)
    }
  }

  const handleStatusChange = async (category: Categoria) => {
    const consulta = consultaAtual.current
    try {
      await atualizarStatusCategoria(category.id, !category.ativo)
      await recarregarAtual.current()
    } catch (error) {
      if (consulta === consultaAtual.current) {
        setFeedback(error instanceof ApiError ? error.message : 'Não foi possível alterar o status.')
      }
    }
  }

  const handleDelete = async () => {
    if (!categoryToDelete) return
    setIsSaving(true)
    try {
      await excluirCategoria(categoryToDelete.id)
      await recarregar()
      setFeedback(null)
    } catch (error) {
      setFeedback(error instanceof ApiError ? error.message : 'Não foi possível excluir a categoria.')
    } finally {
      setCategoryToDelete(null)
      setIsSaving(false)
    }
  }

  const columns = [
    {
      key: 'nome',
      label: 'Categoria',
      render: (category: Categoria) => (
        <div>
          <p className="font-medium">{category.nome}</p>
          <p className="text-xs text-muted-foreground">
            {category.tipo === 'receita' ? 'Receita' : 'Despesa'}
          </p>
        </div>
      ),
    },
    {
      key: 'transactions',
      label: 'Lançamentos',
      render: (category: Categoria) => category.quantidade_lancamentos,
    },
    {
      key: 'total',
      label: 'Total vinculado',
      render: (category: Categoria) => (
        <span className={category.tipo === 'receita' ? 'font-medium text-success' : 'font-medium text-destructive'}>
          {formatCurrency(category.valor_total)}
        </span>
      ),
    },
    {
      key: 'status',
      label: 'Status',
      render: (category: Categoria) => (
        <StatusBadge
          status={category.ativo ? 'ativo' : 'inativo'}
          label={category.ativo ? 'Ativa' : 'Inativa'}
        />
      ),
    },
    {
      key: 'actions',
      label: 'Ações',
      className: 'text-right',
      render: (category: Categoria) => (
        <div className="flex justify-end gap-2">
          <Button
            variant="outline"
            size="sm"
            leadingIcon={category.ativo
              ? <PowerOff className="h-3.5 w-3.5" aria-hidden="true" />
              : <Power className="h-3.5 w-3.5" aria-hidden="true" />}
            onClick={(event) => {
              event.stopPropagation()
              void handleStatusChange(category)
            }}
          >
            {category.ativo ? 'Desativar' : 'Ativar'}
          </Button>
          <Button
            variant="ghost"
            size="sm"
            leadingIcon={<Pencil className="h-3.5 w-3.5" aria-hidden="true" />}
            onClick={(event) => {
              event.stopPropagation()
              openEdit(category)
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
              setCategoryToDelete(category)
            }}
          >
            Excluir
          </Button>
        </div>
      ),
    },
  ]

  return (
    <DashboardLayout title="Categorias" subtitle="Organize receitas e despesas por classificação">
      <ContentCard
        title="Categorias financeiras"
        subtitle="Categorias ativas ficam disponíveis nos lançamentos."
        action={{ label: 'Nova categoria', onClick: openCreate }}
      >
        <FilterBar
          searchValue={search}
          onSearchChange={setSearch}
          searchPlaceholder="Buscar por categoria"
          filters={[
            {
              label: 'Tipo da categoria',
              value: type,
              onChange: setType,
              options: [
                { value: 'todos', label: 'Todos os tipos' },
                { value: 'receita', label: 'Receitas' },
                { value: 'despesa', label: 'Despesas' },
              ],
            },
            {
              label: 'Status da categoria',
              value: status,
              onChange: setStatus,
              options: [
                { value: 'todos', label: 'Todos os status' },
                { value: 'ativo', label: 'Ativas' },
                { value: 'inativo', label: 'Inativas' },
              ],
            },
          ]}
        />

        {feedback && (
          <div role="alert" className="mb-4 rounded-lg border border-destructive/30 bg-destructive/10 px-4 py-3 text-sm text-destructive">
            {feedback}
          </div>
        )}

        {isLoading ? (
          <LoadingState message="Carregando categorias..." />
        ) : (
          <DataTable
            paginacao={{ pagina, tamanho: resultado.size, totalItens: resultado.total_itens, totalPaginas: resultado.total_paginas, onPageChange: setPagina }}
            columns={columns}
            data={categories}
            keyExtractor={(category) => category.id}
            onRowClick={openEdit}
            emptyMessage={search || type !== 'todos' || status !== 'todos'
              ? 'Nenhuma categoria corresponde aos filtros.'
              : 'Nenhuma categoria cadastrada.'}
          />
        )}
      </ContentCard>

      <Modal
        isOpen={isFormOpen}
        onClose={() => setIsFormOpen(false)}
        title={editingCategory ? 'Editar categoria' : 'Nova categoria'}
        descricao="Defina onde esta categoria poderá ser utilizada."
      >
        <ValidatedForm className="space-y-4" onSubmit={() => void handleSubmit()}>
          <Input
            id="category-nome"
            label="Nome"
            placeholder="Ex: Software e ferramentas"
            value={form.nome}
            onChange={(event) => {
              setForm((current) => ({ ...current, nome: event.target.value }))
              setFormError(null)
            }}
            error={formError && form.nome.trim().length < 2 ? formError : undefined}
            required
          />
          <Select
            id="category-type"
            label="Tipo"
            value={form.tipo}
            onChange={(event) => setForm((current) => ({
              ...current,
              tipo: event.target.value as TipoCategoria,
            }))}
            options={[
              { value: 'receita', label: 'Receita' },
              { value: 'despesa', label: 'Despesa' },
            ]}
            required
          />
          <label className="flex items-center gap-3 rounded-lg border border-border bg-secondary/30 p-4">
            <input
              type="checkbox"
              checked={form.isActive}
              onChange={(event) => setForm((current) => ({ ...current, isActive: event.target.checked }))}
              className="h-4 w-4 accent-primary"
            />
            <span className="text-sm font-medium text-foreground">Categoria ativa</span>
          </label>

          {formError && <p role="alert" className="text-sm text-destructive">{formError}</p>}

          <div className="flex justify-end gap-3 pt-2">
            <Button type="button" variant="outline" onClick={() => setIsFormOpen(false)}>
              Cancelar
            </Button>
            <Button type="submit" isLoading={isSaving}>
              {editingCategory ? 'Salvar alterações' : 'Criar categoria'}
            </Button>
          </div>
        </ValidatedForm>
      </Modal>

      <ConfirmModal
        isOpen={Boolean(categoryToDelete)}
        onClose={() => setCategoryToDelete(null)}
        onConfirm={() => void handleDelete()}
        title="Excluir categoria"
        message={`Deseja excluir ${categoryToDelete?.nome ?? 'esta categoria'}? Categorias vinculadas devem ser desativadas.`}
        confirmLabel="Excluir"
        variant="danger"
        isLoading={isSaving}
      />
    </DashboardLayout>
  )
}
