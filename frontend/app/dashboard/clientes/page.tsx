'use client'

import { LoadingState } from '@/components/dashboard/ui-states'

import { useBuscaDigitada, useListaPaginada } from '@/components/dashboard/use-lista-paginada'

import { useCallback, useEffect, useRef, useState } from 'react'
import { useRouter } from 'next/navigation'
import { Pencil, Power, PowerOff, Trash2 } from 'lucide-react'
import { DashboardLayout } from '@/components/dashboard/layout'
import { ContentCard } from '@/components/dashboard/cards'
import { Button } from '@/components/dashboard/buttons'
import { DataTable, StatusBadge } from '@/components/dashboard/data-table'
import { FilterBar } from '@/components/dashboard/filters'
import { ConfirmModal } from '@/components/dashboard/modal'
import { ApiError } from '@/lib/api'
import {
  Client,
  deleteClient,
  listClients,
  updateClientStatus,
} from '@/lib/clients'
import { maskDocument, maskPhone } from '@/lib/masks'

export default function ClientesPage() {
  const router = useRouter()
  const [search, setSearch] = useState('')
  const [status, setStatus] = useState('todos')
  const [clientToDelete, setClientToDelete] = useState<Client | null>(null)
  const [isDeleting, setIsDeleting] = useState(false)

  const busca = useBuscaDigitada(search)
  const { resultado, pagina, setPagina, isLoading, feedback, setFeedback, recarregar } = useListaPaginada<Client>(
    (pagina) => listClients(busca, status, pagina),
    JSON.stringify([busca, status]),
  )
  const clients = resultado.itens
  const consultaAtual = useRef(0)
  const recarregarAtual = useRef(recarregar)
  recarregarAtual.current = recarregar

  const handleStatusChange = async (client: Client) => {
    try {
      const updated = await updateClientStatus(client.id, !client.ativo)
      await recarregar()
      setFeedback(null)
    } catch (error) {
      setFeedback(error instanceof ApiError ? error.message : 'Não foi possível alterar o status.')
    }
  }

  const handleDelete = async () => {
    if (!clientToDelete) return
    setIsDeleting(true)
    try {
      await deleteClient(clientToDelete.id)
      await recarregar()
      setClientToDelete(null)
      setFeedback(null)
    } catch (error) {
      setFeedback(error instanceof ApiError ? error.message : 'Não foi possível excluir o cliente.')
      setClientToDelete(null)
    } finally {
      setIsDeleting(false)
    }
  }

  const columns = [
    {
      key: 'nome',
      label: 'Cliente',
      render: (client: Client) => (
        <div>
          <p className="font-medium">{client.nome}</p>
          <p className="text-xs text-muted-foreground">{client.nome_empresa}</p>
        </div>
      ),
    },
    {
      key: 'contact',
      label: 'Contato',
      render: (client: Client) => (
        <div>
          <p>{client.email}</p>
          <p className="text-xs text-muted-foreground">{maskPhone(client.telefone)}</p>
        </div>
      ),
    },
    {
      key: 'documento',
      label: 'CPF/CNPJ',
      render: (client: Client) => maskDocument(client.documento),
    },
    {
      key: 'status',
      label: 'Status',
      render: (client: Client) => (
        <StatusBadge status={client.ativo ? 'ativo' : 'inativo'} label={client.ativo ? 'Ativo' : 'Inativo'} />
      ),
    },
    {
      key: 'actions',
      label: 'Ações',
      className: 'text-right',
      render: (client: Client) => (
        <div className="flex justify-end gap-2">
          <Button
            variant="outline"
            size="sm"
            leadingIcon={client.ativo
              ? <PowerOff className="h-3.5 w-3.5" aria-hidden="true" />
              : <Power className="h-3.5 w-3.5" aria-hidden="true" />
            }
            onClick={(event) => {
              event.stopPropagation()
              void handleStatusChange(client)
            }}
          >
            {client.ativo ? 'Desativar' : 'Ativar'}
          </Button>
          <Button
            variant="ghost"
            size="sm"
            leadingIcon={<Pencil className="h-3.5 w-3.5" aria-hidden="true" />}
            onClick={(event) => {
              event.stopPropagation()
              router.push(`/dashboard/clientes/${client.id}/editar`)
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
              setClientToDelete(client)
            }}
          >
            Excluir
          </Button>
        </div>
      ),
    },
  ]

  return (
    <DashboardLayout title="Clientes" subtitle="Gerencie os clientes da empresa">
      <ContentCard
        title="Lista de clientes"
        subtitle="Cadastre, localize e mantenha os dados dos seus clientes."
        action={{ label: 'Novo cliente', onClick: () => router.push('/dashboard/clientes/novo') }}
      >
        <FilterBar
          searchValue={search}
          onSearchChange={setSearch}
          searchPlaceholder="Buscar por nome, empresa, e-mail ou documento"
          filters={[
            {
              label: 'Status do cliente',
              value: status,
              onChange: setStatus,
              options: [
                { value: 'todos', label: 'Todos os status' },
                { value: 'ativo', label: 'Ativos' },
                { value: 'inativo', label: 'Inativos' },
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
          <LoadingState message="Carregando clientes..." />
        ) : (
          <DataTable
            paginacao={{ pagina, tamanho: resultado.size, totalItens: resultado.total_itens, totalPaginas: resultado.total_paginas, onPageChange: setPagina }}
            columns={columns}
            data={clients}
            keyExtractor={(client) => client.id}
            onRowClick={(client) => router.push(`/dashboard/clientes/${client.id}/editar`)}
            emptyMessage={search || status !== 'todos' ? 'Nenhum cliente corresponde aos filtros.' : 'Nenhum cliente cadastrado.'}
          />
        )}
      </ContentCard>

      <ConfirmModal
        isOpen={Boolean(clientToDelete)}
        onClose={() => setClientToDelete(null)}
        onConfirm={() => void handleDelete()}
        title="Excluir cliente"
        message={`Deseja excluir ${clientToDelete?.nome ?? 'este cliente'}? Esta ação não pode ser desfeita.`}
        confirmLabel="Excluir"
        variant="danger"
        isLoading={isDeleting}
      />
    </DashboardLayout>
  )
}
