'use client'

import { LoadingState } from '@/components/dashboard/ui-states'

import { useBuscaDigitada, useListaPaginada } from '@/components/dashboard/use-lista-paginada'

import { useCallback, useEffect, useRef, useState } from 'react'
import { useRouter } from 'next/navigation'
import { Kanban, Pencil, Trash2 } from 'lucide-react'

import { ApiError } from '@/lib/api'
import { formatCurrency } from '@/lib/masks'
import {
  Project,
  ProjectStatus,
  deleteProject,
  listProjects,
  projectStatusOptions,
  updateProjectStatus,
} from '@/lib/projects'
import { Button } from '@/components/dashboard/buttons'
import { DashboardLayout } from '@/components/dashboard/layout'
import { ContentCard } from '@/components/dashboard/cards'
import { DataTable } from '@/components/dashboard/data-table'
import { FilterBar } from '@/components/dashboard/filters'
import { ConfirmModal, Modal } from '@/components/dashboard/modal'
import { Textarea } from '@/components/dashboard/form-elements'

export default function ProjetosPage() {
  const router = useRouter()
  const [cancelando, setCancelando] = useState<Project | null>(null)
  const [motivo, setMotivo] = useState('')
  const [cancelError, setCancelError] = useState<string | null>(null)
  const [isCancelling, setIsCancelling] = useState(false)
  const [search, setSearch] = useState('')
  const [status, setStatus] = useState('todos')
  const [projectToDelete, setProjectToDelete] = useState<Project | null>(null)
  const [isDeleting, setIsDeleting] = useState(false)

  const busca = useBuscaDigitada(search)
  const { resultado, setResultado, pagina, setPagina, isLoading, feedback, setFeedback, recarregar } = useListaPaginada<Project>(
    (pagina) => listProjects(busca, status, pagina),
    JSON.stringify([busca, status]),
  )
  const projects = resultado.itens
  const consultaAtual = useRef(0)
  const recarregarAtual = useRef(recarregar)
  recarregarAtual.current = recarregar

  const handleStatusChange = async (project: Project, nextStatus: ProjectStatus) => {
    if (project.status === 'cancelado') return
    if (nextStatus === 'cancelado') { setCancelando(project); setMotivo(''); setCancelError(null); return }
    try {
      const updated = await updateProjectStatus(project.id, nextStatus)
      setResultado((atual) => ({
        ...atual,
        itens: atual.itens.map((item) => item.id === project.id ? { ...item, ...updated } : item),
      }))
      setFeedback(null)
    } catch (error) {
      setFeedback(error instanceof ApiError ? error.message : 'Não foi possível alterar o status.')
    }
  }

  const handleDelete = async () => {
    if (!projectToDelete || projectToDelete.orcamento_id) return
    setIsDeleting(true)
    try {
      await deleteProject(projectToDelete.id)
      await recarregar()
      setProjectToDelete(null)
      setFeedback(null)
    } catch (error) {
      setFeedback(error instanceof ApiError ? error.message : 'Não foi possível excluir o projeto.')
      setProjectToDelete(null)
    } finally {
      setIsDeleting(false)
    }
  }

  const columns = [
    {
      key: 'nome',
      label: 'Projeto',
      render: (project: Project) => (
        <div>
          <p className="font-medium">{project.nome}</p>
          <p className="max-w-56 truncate text-xs text-muted-foreground">{project.descricao || 'Sem descrição'}</p>
        </div>
      ),
    },
    {
      key: 'client',
      label: 'Cliente',
      render: (project: Project) => (
        <div>
          <p>{project.cliente_nome}</p>
          <p className="text-xs text-muted-foreground">{project.cliente_nome_empresa}</p>
        </div>
      ),
    },
    {
      key: 'financial',
      label: 'Financeiro',
      render: (project: Project) => {
        const result = Number(project.receita_prevista) - Number(project.custo_previsto)
        return (
          <div>
            <p>{formatCurrency(project.receita_prevista)}</p>
            <p className={`text-xs ${result >= 0 ? 'text-success' : 'text-destructive'}`}>
              Resultado: {formatCurrency(result)}
            </p>
          </div>
        )
      },
    },
    {
      key: 'status',
      label: 'Status',
      render: (project: Project) => (
        <select
          aria-label={`Status de ${project.nome}`}
          value={project.status}
          disabled={project.status === 'cancelado'}
          onClick={(event) => event.stopPropagation()}
          onChange={(event) => void handleStatusChange(project, event.target.value as ProjectStatus)}
          className="rounded-lg border border-border bg-input px-2.5 py-2 text-sm text-foreground focus:outline-none focus:ring-2 focus:ring-ring"
        >
          {projectStatusOptions.map((option) => (
            <option key={option.value} value={option.value}>{option.label}</option>
          ))}
        </select>
      ),
    },
    {
      key: 'actions',
      label: 'Ações',
      className: 'text-right',
      render: (project: Project) => (
        <div className="flex justify-end gap-2">
          <Button
            variant="outline"
            size="sm"
            className="border-sky-200 bg-sky-50 text-sky-700 hover:bg-sky-100 hover:text-sky-800"
            leadingIcon={<Kanban className="h-3.5 w-3.5" aria-hidden="true" />}
            onClick={(event) => {
              event.stopPropagation()
              router.push(`/dashboard/projetos/${project.id}`)
            }}
          >
            Ver andamento
          </Button>
          <Button
            variant="ghost"
            size="sm"
            leadingIcon={<Pencil className="h-3.5 w-3.5" aria-hidden="true" />}
            onClick={(event) => {
              event.stopPropagation()
              router.push(`/dashboard/projetos/${project.id}/editar`)
            }}
          >
            Editar
          </Button>
          {!project.orcamento_id && <Button
            variant="destructiveSoft"
            size="sm"
            leadingIcon={<Trash2 className="h-3.5 w-3.5" aria-hidden="true" />}
            onClick={(event) => {
              event.stopPropagation()
              setProjectToDelete(project)
            }}
          >
            Excluir
          </Button>}
        </div>
      ),
    },
  ]

  return (
    <DashboardLayout title="Projetos" subtitle="Projetos e campanhas da operação">
      <ContentCard
        title="Lista de projetos"
        subtitle="Acompanhe clientes, valores previstos e andamento."
        action={{ label: 'Novo projeto', onClick: () => router.push('/dashboard/projetos/novo') }}
      >
        <FilterBar
          searchValue={search}
          onSearchChange={setSearch}
          searchPlaceholder="Buscar por projeto ou cliente"
          filters={[
            {
              label: 'Status do projeto',
              value: status,
              onChange: setStatus,
              options: [
                { value: 'todos', label: 'Todos os status' },
                ...projectStatusOptions,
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
          <LoadingState message="Carregando projetos..." />
        ) : (
          <DataTable
            paginacao={{ pagina, tamanho: resultado.size, totalItens: resultado.total_itens, totalPaginas: resultado.total_paginas, onPageChange: setPagina }}
            columns={columns}
            data={projects}
            keyExtractor={(project) => project.id}
            onRowClick={(project) => router.push(`/dashboard/projetos/${project.id}`)}
            emptyMessage={search || status !== 'todos' ? 'Nenhum projeto corresponde aos filtros.' : 'Nenhum projeto cadastrado.'}
          />
        )}
      </ContentCard>

      <Modal isOpen={Boolean(cancelando)} onClose={() => { if (!isCancelling) setCancelando(null) }} title="Cancelar projeto">
        <form className="space-y-4" onSubmit={async event => {
          event.preventDefault()
          if (!cancelando || isCancelling) return
          setIsCancelling(true)
          try { await updateProjectStatus(cancelando.id, 'cancelado', motivo); setCancelando(null); await recarregar() }
          catch (erro) { setCancelError(erro instanceof Error ? erro.message : 'Não foi possível cancelar.') }
          finally { setIsCancelling(false) }
        }}>
          <Textarea label="Motivo do cancelamento" value={motivo} required minLength={50} disabled={isCancelling} onChange={event => setMotivo(event.target.value)} />
          <p className="text-sm text-muted-foreground">Mínimo de 50 caracteres. O projeto não poderá ser reaberto.</p>
          {cancelError && <p role="alert" className="text-destructive">{cancelError}</p>}
          <Button type="submit" isLoading={isCancelling}>Confirmar cancelamento</Button>
        </form>
      </Modal>
      <ConfirmModal
        isOpen={Boolean(projectToDelete)}
        onClose={() => setProjectToDelete(null)}
        onConfirm={() => void handleDelete()}
        title="Excluir projeto"
        message={`Deseja excluir ${projectToDelete?.nome ?? 'este projeto'}? Esta ação não pode ser desfeita.`}
        confirmLabel="Excluir"
        variant="danger"
        isLoading={isDeleting}
      />
    </DashboardLayout>
  )
}
