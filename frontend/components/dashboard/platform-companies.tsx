'use client'

import { useState } from 'react'

import { DataTable } from '@/components/dashboard/data-table'
import { FilterBar } from '@/components/dashboard/filters'
import { EmptyState, ErrorState, LoadingState } from '@/components/dashboard/ui-states'
import { useBuscaDigitada } from '@/components/dashboard/use-lista-paginada'
import {
  type EmpresaAdministrativa,
  type StatusAssinatura,
  type StatusEmpresa,
  STATUS_ASSINATURA,
  STATUS_EMPRESA,
  formatarInstante,
  listarEmpresas,
} from '@/lib/platform-administration'

import { BadgeAcesso, BadgeStatusAssinatura, BadgeStatusEmpresa, type PropsPlataforma, useListagemPlataforma } from './platform-administration'

export function PlatformCompanies({ aoPerderPermissao }: PropsPlataforma) {
  const [busca, setBusca] = useState('')
  const [statusEmpresa, setStatusEmpresa] = useState<StatusEmpresa | ''>('')
  const [statusAssinatura, setStatusAssinatura] = useState<StatusAssinatura | ''>('')
  const buscaDigitada = useBuscaDigitada(busca)

  const listagem = useListagemPlataforma<EmpresaAdministrativa>(
    (pagina) => listarEmpresas({ busca: buscaDigitada, status_empresa: statusEmpresa, status_assinatura: statusAssinatura }, pagina),
    JSON.stringify([buscaDigitada, statusEmpresa, statusAssinatura]),
    aoPerderPermissao,
  )

  const columns = [
    {
      key: 'nome',
      label: 'Empresa',
      render: (empresa: EmpresaAdministrativa) => (
        <div>
          <p className="font-medium">{empresa.nome}</p>
          <p className="text-xs text-muted-foreground">#{empresa.id}</p>
        </div>
      ),
    },
    {
      key: 'status',
      label: 'Situação',
      render: (empresa: EmpresaAdministrativa) => <BadgeStatusEmpresa status={empresa.status} />,
    },
    {
      key: 'assinatura',
      label: 'Assinatura',
      render: (empresa: EmpresaAdministrativa) => (
        <div>
          {empresa.assinatura ? (
            <>
              <BadgeStatusAssinatura status={empresa.assinatura.status} />
              <p className="text-xs text-muted-foreground mt-1">Plano {empresa.assinatura.plano_codigo}</p>
            </>
          ) : (
            <span className="text-sm text-muted-foreground">Sem assinatura</span>
          )}
        </div>
      ),
    },
    {
      key: 'validade',
      label: 'Validade',
      render: (empresa: EmpresaAdministrativa) => (
        <span className="text-sm">{formatarInstante(empresa.assinatura?.expira_em)}</span>
      ),
    },
    {
      key: 'acesso',
      label: 'Acesso',
      render: (empresa: EmpresaAdministrativa) => <BadgeAcesso permitido={Boolean(empresa.assinatura?.acesso_permitido)} />,
    },
  ]

  return (
    <div className="space-y-4">
      <FilterBar
        searchValue={busca}
        onSearchChange={setBusca}
        searchPlaceholder="Buscar por nome da empresa"
        filters={[
          {
            label: 'Situação da empresa',
            value: statusEmpresa,
            onChange: (valor) => setStatusEmpresa(valor as StatusEmpresa | ''),
            options: [
              { value: '', label: 'Todas as empresas' },
              ...STATUS_EMPRESA.map((item) => ({ value: item, label: item })),
            ],
          },
          {
            label: 'Situação da assinatura',
            value: statusAssinatura,
            onChange: (valor) => setStatusAssinatura(valor as StatusAssinatura | ''),
            options: [
              { value: '', label: 'Todas as assinaturas' },
              ...STATUS_ASSINATURA.map((item) => ({ value: item, label: item })),
            ],
          },
        ]}
      />

      {listagem.erro && (
        <div role="alert" className="rounded-lg border border-destructive/30 bg-destructive/10 px-4 py-3 text-sm text-destructive">
          {listagem.erro}
        </div>
      )}

      {listagem.carregando ? (
        <LoadingState message="Carregando empresas..." />
      ) : listagem.erro ? (
        <ErrorState message={listagem.erro} onRetry={listagem.recarregar} />
      ) : listagem.itens.length === 0 ? (
        <EmptyState
          title="Nenhuma empresa encontrada"
          descricao="Ajuste a busca ou os filtros para ver outras empresas."
        />
      ) : (
        <DataTable
          columns={columns}
          data={listagem.itens}
          keyExtractor={(empresa) => empresa.id}
          paginacao={{
            pagina: listagem.pagina,
            tamanho: listagem.tamanho,
            totalItens: listagem.totalItens,
            totalPaginas: listagem.totalPaginas,
            onPageChange: listagem.irPara,
          }}
        />
      )}
    </div>
  )
}
