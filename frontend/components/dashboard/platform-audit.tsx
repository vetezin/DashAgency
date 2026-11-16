'use client'

import { useState } from 'react'

import { DataTable } from '@/components/dashboard/data-table'
import { Select } from '@/components/dashboard/form-elements'
import { EmptyState, ErrorState, LoadingState } from '@/components/dashboard/ui-states'
import {
  type AcaoAuditoria,
  type AuditoriaPlataforma,
  ACOES_AUDITORIA,
  comporInstante,
  formatarInstante,
  listarAuditoria,
} from '@/lib/platform-administration'

import { CampoInstante, type PropsPlataforma, useListagemPlataforma } from './platform-administration'

function identificadorInvalido(valor: string): boolean {
  if (valor.trim() === '') return false
  const numero = Number(valor.trim())
  return !Number.isInteger(numero) || numero <= 0
}

export function PlatformAudit({ aoPerderPermissao }: PropsPlataforma) {
  const [empresaId, setEmpresaId] = useState('')
  const [atorId, setAtorId] = useState('')
  const [acao, setAcao] = useState<AcaoAuditoria | ''>('')
  const [inicio, setInicio] = useState('')
  const [inicioFuso, setInicioFuso] = useState('00:00')
  const [fim, setFim] = useState('')
  const [fimFuso, setFimFuso] = useState('00:00')

  const empresaInvalida = identificadorInvalido(empresaId)
  const atorInvalido = identificadorInvalido(atorId)
  const empresaValor = empresaInvalida ? null : empresaId.trim() === '' ? null : Number(empresaId.trim())
  const atorValor = atorInvalido ? null : atorId.trim() === '' ? null : Number(atorId.trim())

  const inicioInstante = inicio ? comporInstante(inicio, inicioFuso) : null
  const fimInstante = fim ? comporInstante(fim, fimFuso) : null
  const periodoInvalido = Boolean(
    (inicioInstante && !Number.isFinite(Date.parse(inicioInstante))) ||
    (fimInstante && !Number.isFinite(Date.parse(fimInstante))) ||
    (inicioInstante && fimInstante && Date.parse(inicioInstante) > Date.parse(fimInstante)),
  )
  const filtrosInvalidos = empresaInvalida || atorInvalido || periodoInvalido

  const listagem = useListagemPlataforma<AuditoriaPlataforma>(
    (pagina) => listarAuditoria(
      {
        empresa_id: empresaValor,
        ator_usuario_id: atorValor,
        acao,
        inicio: inicio ? comporInstante(inicio, inicioFuso) : null,
        fim: fim ? comporInstante(fim, fimFuso) : null,
      },
      pagina,
    ),
    JSON.stringify([empresaValor, atorValor, acao, inicio, inicioFuso, fim, fimFuso]),
    aoPerderPermissao,
    !filtrosInvalidos,
  )

  const columns = [
    {
      key: 'ocorrido_em',
      label: 'Quando',
      render: (evento: AuditoriaPlataforma) => (
        <span className="text-sm">{formatarInstante(evento.ocorrido_em)}</span>
      ),
    },
    {
      key: 'acao',
      label: 'Ação',
      render: (evento: AuditoriaPlataforma) => (
        <span className="text-sm font-medium">{evento.acao}</span>
      ),
    },
    {
      key: 'alvos',
      label: 'Alvos',
      render: (evento: AuditoriaPlataforma) => (
        <div className="text-xs text-muted-foreground">
          {evento.empresa_id !== null && <p>Empresa #{evento.empresa_id}</p>}
          {evento.assinatura_id !== null && <p>Assinatura #{evento.assinatura_id}</p>}
          {evento.usuario_alvo_id !== null && <p>Usuário #{evento.usuario_alvo_id}</p>}
          {evento.empresa_id === null && evento.assinatura_id === null && evento.usuario_alvo_id === null && (
            <p>Sem alvo</p>
          )}
        </div>
      ),
    },
    {
      key: 'ator',
      label: 'Ator',
      render: (evento: AuditoriaPlataforma) => (
        <div className="text-sm">
          <p>{evento.ator_operacional ?? 'Operador da plataforma'}</p>
          {evento.ator_usuario_id !== null && (
            <p className="text-xs text-muted-foreground">#{evento.ator_usuario_id}</p>
          )}
        </div>
      ),
    },
    {
      key: 'motivo',
      label: 'Motivo',
      render: (evento: AuditoriaPlataforma) => (
        <span className="text-sm">{evento.motivo}</span>
      ),
    },
    {
      key: 'versoes',
      label: 'Versoes',
      render: (evento: AuditoriaPlataforma) => (
        <span className="text-xs text-muted-foreground">
          {evento.versao_anterior ?? '-'} &rarr; {evento.versao_posterior ?? '-'}
        </span>
      ),
    },
  ]

  return (
    <div className="space-y-4">
      <div className="flex flex-col justify-between gap-4 rounded-xl border border-border bg-background/70 p-3 xl:flex-row xl:items-end">
        <div className="flex flex-wrap items-end gap-3">
          <div className="w-44">
            <Select
              id="auditoria-acao"
              label="Ação registrada"
              value={acao}
              onChange={(event) => setAcao(event.target.value as AcaoAuditoria | '')}
              options={[
                { value: '', label: 'Todas as ações' },
                ...ACOES_AUDITORIA.map((item) => ({ value: item, label: item })),
              ]}
            />
          </div>
          <div className="w-36">
            <label htmlFor="auditoria-empresa" className="block text-sm font-medium text-foreground">
              ID da empresa
            </label>
            <input
              id="auditoria-empresa"
              type="number"
              min={1}
              value={empresaId}
              onChange={(event) => setEmpresaId(event.target.value)}
              className="mt-1.5 w-full px-3 py-2.5 bg-input border border-border rounded-lg text-sm text-foreground"
            />
          </div>
          <div className="w-36">
            <label htmlFor="auditoria-ator" className="block text-sm font-medium text-foreground">
              ID do ator
            </label>
            <input
              id="auditoria-ator"
              type="number"
              min={1}
              value={atorId}
              onChange={(event) => setAtorId(event.target.value)}
              className="mt-1.5 w-full px-3 py-2.5 bg-input border border-border rounded-lg text-sm text-foreground"
            />
          </div>
        </div>
      </div>

      <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
        <CampoInstante
          id="auditoria-inicio"
          label="Início do período"
          valor={inicio}
          deslocamento={inicioFuso}
          aoMudar={(valor, fuso) => {
            setInicio(valor)
            setInicioFuso(fuso)
          }}
        />
        <CampoInstante
          id="auditoria-fim"
          label="Fim do período"
          valor={fim}
          deslocamento={fimFuso}
          aoMudar={(valor, fuso) => {
            setFim(valor)
            setFimFuso(fuso)
          }}
        />
      </div>

      {(empresaInvalida || atorInvalido) && (
        <div role="alert" className="rounded-lg border border-destructive/30 bg-destructive/10 px-4 py-3 text-sm text-destructive">
          Informe identificadores numéricos válidos para empresa e ator.
        </div>
      )}

      {listagem.erro && !listagem.carregando && (
        <div role="alert" className="rounded-lg border border-destructive/30 bg-destructive/10 px-4 py-3 text-sm text-destructive">
          {listagem.erro}
        </div>
      )}

      {periodoInvalido && <div role="alert">Informe um período válido: início deve ser anterior ou igual ao fim.</div>}
      {filtrosInvalidos ? null : listagem.carregando ? (
        <LoadingState message="Carregando auditoria..." />
      ) : listagem.erro ? (
        <ErrorState message={listagem.erro} onRetry={listagem.recarregar} />
      ) : listagem.itens.length === 0 ? (
        <EmptyState title="Nenhum evento encontrado" descricao="Ajuste os filtros para ver outros eventos." />
      ) : (
        <DataTable
          columns={columns}
          data={listagem.itens}
          keyExtractor={(evento) => evento.id}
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
