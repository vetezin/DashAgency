'use client'

import React, { useEffect, useState } from 'react'
import { useParams, useRouter } from 'next/navigation'
import { LayoutGrid, List, Plus, Settings2, Pencil, ArrowLeft, ArrowUp, ArrowDown, Check, X } from 'lucide-react'

import { DashboardLayout } from '@/components/dashboard/layout'
import { ContentCard } from '@/components/dashboard/cards'
import { Button } from '@/components/dashboard/buttons'
import { Input, Select } from '@/components/dashboard/form-elements'
import { LoadingState } from '@/components/dashboard/ui-states'
import { Modal, ConfirmModal } from '@/components/dashboard/modal'

import { getProject, Project } from '@/lib/projects'
import { listarServicosCompletos, Servico } from '@/lib/servicos'
import { formatCurrency } from '@/lib/masks'
import {
  ProjetoServico,
  ColunaKanban,
  listarServicosProjeto,
  adicionarServicoProjeto,
  atualizarQuantidadeProjeto,
  removerServicoProjeto,
  moverServicoProjeto,
  listarColunasKanban,
  salvarColunaKanban,
  excluirColunaKanban,
  ordenarColunasKanban,
} from '@/lib/projeto-servicos'

import { ProjetoServicosLista } from '@/components/dashboard/projeto-servicos-lista'
import { ProjetoKanbanBoard } from '@/components/dashboard/projeto-kanban-board'

export default function DetalhesProjetoPage() {
  const params = useParams<{ id: string }>()
  const router = useRouter()
  const projectId = Number(params.id)

  const [projeto, setProjeto] = useState<Project | null>(null)
  const [servicosItem, setServicosItem] = useState<ProjetoServico[]>([])
  const [colunas, setColunas] = useState<ColunaKanban[]>([])
  const [catalogoServicos, setCatalogoServicos] = useState<Servico[]>([])

  const [visao, setVisao] = useState<'kanban' | 'lista'>('kanban')
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState(false)
  const [feedback, setFeedback] = useState<string | null>(null)

  // Modais
  const [modalAddServico, setModalAddServico] = useState(false)
  const [novoServicoId, setNovoServicoId] = useState('')
  const [novaQtd, setNovaQtd] = useState('1')

  const [modalColunas, setModalColunas] = useState(false)
  const [nomeNovaColuna, setNomeNovaColuna] = useState('')
  const [colunaEditandoId, setColunaEditandoId] = useState<number | null>(null)
  const [nomeEditandoColuna, setNomeEditandoColuna] = useState('')
  const [colunaExcluir, setColunaExcluir] = useState<ColunaKanban | null>(null)

  useEffect(() => {
    if (!Number.isInteger(projectId) || projectId <= 0) {
      setLoading(false)
      return
    }
    let ignore = false
    setLoading(true)
    Promise.all([
      getProject(projectId),
      listarServicosProjeto(projectId),
      listarColunasKanban(),
      listarServicosCompletos('', 'ativo'),
    ])
      .then(([proj, itens, cols, cat]) => {
        if (ignore) return
        setProjeto(proj)
        setServicosItem(itens)
        setColunas(cols)
        setCatalogoServicos(cat)
        setFeedback(null)
      })
      .catch(err => {
        if (ignore) return
        setFeedback(err instanceof Error ? err.message : 'Erro ao carregar dados do projeto.')
      })
      .finally(() => {
        if (!ignore) setLoading(false)
      })
    return () => { ignore = true }
  }, [projectId])

  const recarregarProjetoEItens = async () => {
    const [proj, itens] = await Promise.all([
      getProject(projectId),
      listarServicosProjeto(projectId),
    ])
    setProjeto(proj)
    setServicosItem(itens)
  }

  const handleAdicionarServico = async (e: React.FormEvent) => {
    e.preventDefault()
    if (!novoServicoId) return
    setBusy(true)
    try {
      await adicionarServicoProjeto(projectId, Number(novoServicoId), novaQtd)
      await recarregarProjetoEItens()
      setModalAddServico(false)
      setNovoServicoId('')
      setNovaQtd('1')
      setFeedback(null)
    } catch (err) {
      setFeedback(err instanceof Error ? err.message : 'Não foi possível adicionar o serviço.')
    } finally {
      setBusy(false)
    }
  }

  const handleAtualizarQuantidade = async (itemId: number, quantidade: string) => {
    setBusy(true)
    try {
      await atualizarQuantidadeProjeto(projectId, itemId, quantidade)
      await recarregarProjetoEItens()
      setFeedback(null)
    } catch (err) {
      setFeedback(err instanceof Error ? err.message : 'Não foi possível atualizar a quantidade.')
    } finally {
      setBusy(false)
    }
  }

  const handleRemoverServico = async (itemId: number) => {
    if (servicosItem.length <= 1) {
      setFeedback('O projeto deve conter pelo menos 1 serviço.')
      return
    }
    setBusy(true)
    try {
      await removerServicoProjeto(projectId, itemId)
      await recarregarProjetoEItens()
      setFeedback(null)
    } catch (err) {
      setFeedback(err instanceof Error ? err.message : 'Não foi possível remover o serviço.')
    } finally {
      setBusy(false)
    }
  }

  const handleMoverServico = async (itemId: number, colunaId: number) => {
    setBusy(true)
    try {
      await moverServicoProjeto(projectId, itemId, colunaId)
      await recarregarProjetoEItens()
      setFeedback(null)
    } catch (err) {
      setFeedback(err instanceof Error ? err.message : 'Não foi possível alterar o status do serviço.')
    } finally {
      setBusy(false)
    }
  }

  const handleCriarColuna = async (e: React.FormEvent) => {
    e.preventDefault()
    if (!nomeNovaColuna.trim()) return
    setBusy(true)
    try {
      await salvarColunaKanban(nomeNovaColuna)
      const cols = await listarColunasKanban()
      setColunas(cols)
      setNomeNovaColuna('')
      setFeedback(null)
    } catch (err) {
      setFeedback(err instanceof Error ? err.message : 'Erro ao criar coluna.')
    } finally {
      setBusy(false)
    }
  }

  const handleRenomearColuna = async (id: number) => {
    if (!nomeEditandoColuna.trim()) return
    setBusy(true)
    try {
      await salvarColunaKanban(nomeEditandoColuna, id)
      const cols = await listarColunasKanban()
      setColunas(cols)
      setColunaEditandoId(null)
      setNomeEditandoColuna('')
      setFeedback(null)
    } catch (err) {
      setFeedback(err instanceof Error ? err.message : 'Erro ao renomear coluna.')
    } finally {
      setBusy(false)
    }
  }

  const handleMoverOrdemColuna = async (index: number, direcao: -1 | 1) => {
    const ordenadas = [...colunas].sort((a, b) => a.ordem - b.ordem)
    const destino = index + direcao
    if (destino < 0 || destino >= ordenadas.length) return
    ;[ordenadas[index], ordenadas[destino]] = [ordenadas[destino], ordenadas[index]]
    setBusy(true)
    try {
      await ordenarColunasKanban(ordenadas.map(c => c.id))
      const cols = await listarColunasKanban()
      setColunas(cols)
      setFeedback(null)
    } catch (err) {
      setFeedback(err instanceof Error ? err.message : 'Erro ao reordenar colunas.')
    } finally {
      setBusy(false)
    }
  }

  const handleExcluirColuna = async () => {
    if (!colunaExcluir || colunaExcluir.essencial || busy) return
    setBusy(true)
    try {
      await excluirColunaKanban(colunaExcluir.id)
      setColunaExcluir(null)
      await Promise.all([
        listarColunasKanban().then(setColunas),
        recarregarProjetoEItens(),
      ])
      setFeedback(null)
    } catch (err) {
      setFeedback(err instanceof Error ? err.message : 'Erro ao excluir coluna.')
    } finally {
      setBusy(false)
    }
  }

  const handleExportCSV = () => {
    const header = ['Descrição', 'Valor Unit.', 'Coluna', 'Quantidade', 'Subtotal']
    const rows = servicosItem.map(s => [
      s.descricao,
      Number(s.valor_unitario).toFixed(2),
      colunas.find(c => c.id === s.coluna_id)?.nome || '',
      s.quantidade,
      Number(s.subtotal).toFixed(2)
    ])
    const csvContent = [header, ...rows].map(e => e.join(',')).join('\n')
    const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' })
    const link = document.createElement('a')
    link.href = URL.createObjectURL(blob)
    link.download = `servicos_projeto_${projectId}.csv`
    link.click()
  }

  if (loading) {
    return (
      <DashboardLayout title="Carregando projeto..." subtitle="">
        <LoadingState message="Buscando detalhes do projeto..." />
      </DashboardLayout>
    )
  }

  if (!projeto) {
    return (
      <DashboardLayout title="Projeto não encontrado" subtitle="">
        <div role="alert" className="rounded-lg border border-destructive/30 bg-destructive/10 p-4 text-destructive">
          {feedback || 'O projeto solicitado não existe ou você não tem permissão para acessá-lo.'}
        </div>
      </DashboardLayout>
    )
  }

  return (
    <DashboardLayout
      title={projeto.nome}
      subtitle={`Cliente: ${projeto.cliente_nome} | Receita Prevista: ${formatCurrency(projeto.receita_prevista)} ${
        projeto.valor_negociado && Number(projeto.receita_prevista) > Number(projeto.valor_negociado)
          ? '⚠️ (Orçamento excedido)'
          : ''
      }`}
    >
      <div className="flex flex-col gap-6">
        {/* Barra Superior de Ações e Troca de Visão */}
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div className="flex items-center gap-2">
            <Button
              variant="outline"
              size="sm"
              leadingIcon={<ArrowLeft className="h-4 w-4" aria-hidden="true" />}
              onClick={() => router.push('/dashboard/projetos')}
            >
              Voltar
            </Button>
            <Button
              variant="outline"
              size="sm"
              leadingIcon={<Pencil className="h-4 w-4" aria-hidden="true" />}
              onClick={() => router.push(`/dashboard/projetos/${projectId}/editar`)}
            >
              Editar Cadastro
            </Button>
          </div>

          <div className="flex flex-wrap items-center gap-2">
            {/* Alternador Kanban / Lista */}
            <div className="flex items-center rounded-lg border border-border bg-card p-1 shadow-sm">
              <button
                type="button"
                onClick={() => setVisao('kanban')}
                className={`flex items-center gap-1.5 rounded-md px-3 py-1.5 text-xs font-medium transition-colors ${
                  visao === 'kanban' ? 'bg-primary text-primary-foreground shadow-sm' : 'text-muted-foreground hover:text-foreground'
                }`}
              >
                <LayoutGrid className="h-3.5 w-3.5" aria-hidden="true" />
                Kanban
              </button>
              <button
                type="button"
                onClick={() => setVisao('lista')}
                className={`flex items-center gap-1.5 rounded-md px-3 py-1.5 text-xs font-medium transition-colors ${
                  visao === 'lista' ? 'bg-primary text-primary-foreground shadow-sm' : 'text-muted-foreground hover:text-foreground'
                }`}
              >
                <List className="h-3.5 w-3.5" aria-hidden="true" />
                Lista
              </button>
            </div>

            <Button
              variant="outline"
              size="sm"
              leadingIcon={<Settings2 className="h-4 w-4" aria-hidden="true" />}
              onClick={() => setModalColunas(true)}
            >
              Colunas
            </Button>

            <Button
              variant="outline"
              size="sm"
              leadingIcon={<List className="h-4 w-4" aria-hidden="true" />}
              onClick={handleExportCSV}
            >
              Exportar CSV
            </Button>

            <Button
              variant="primary"
              size="sm"
              leadingIcon={<Plus className="h-4 w-4" aria-hidden="true" />}
              onClick={() => setModalAddServico(true)}
            >
              Adicionar Serviço
            </Button>
          </div>
        </div>

        {feedback && (
          <div role="alert" className="rounded-lg border border-destructive/30 bg-destructive/10 px-4 py-3 text-sm text-destructive">
            {feedback}
          </div>
        )}

        {/* Visão Ativa: Kanban ou Lista */}
        <ContentCard
          title={visao === 'kanban' ? 'Quadro de Serviços' : 'Lista de Serviços'}
          subtitle="Gerencie o andamento e as quantidades dos serviços do projeto."
        >
          {visao === 'kanban' ? (
            <ProjetoKanbanBoard
              itens={servicosItem}
              colunas={colunas}
              busy={busy}
              onMover={handleMoverServico}
            />
          ) : (
            <ProjetoServicosLista
              itens={servicosItem}
              colunas={colunas}
              busy={busy}
              onQuantidade={handleAtualizarQuantidade}
              onRemover={handleRemoverServico}
              onMover={handleMoverServico}
            />
          )}
        </ContentCard>

        {/* Modal: Adicionar Serviço ao Projeto */}
        <Modal
          isOpen={modalAddServico}
          onClose={() => { if (!busy) setModalAddServico(false) }}
          title="Adicionar Serviço ao Projeto"
        >
          <form onSubmit={handleAdicionarServico} className="space-y-4">
            <Select
              label="Serviço do Catálogo"
              required
              value={novoServicoId}
              onChange={e => setNovoServicoId(e.target.value)}
              options={[
                { value: '', label: 'Selecione um serviço...' },
                ...catalogoServicos.map(s => ({
                  value: String(s.id),
                  label: `${s.nome} (R$ ${Number(s.preco_base).toLocaleString('pt-BR', { minimumFractionDigits: 2 })})`,
                })),
              ]}
            />
            <Input
              label="Quantidade Inicial"
              type="number"
              step="0.001"
              min="0.001"
              required
              value={novaQtd}
              onChange={e => setNovaQtd(e.target.value)}
            />
            <div className="flex justify-end gap-2 pt-2">
              <Button type="button" variant="outline" disabled={busy} onClick={() => setModalAddServico(false)}>
                Cancelar
              </Button>
              <Button type="submit" variant="primary" isLoading={busy} disabled={!novoServicoId}>
                Adicionar
              </Button>
            </div>
          </form>
        </Modal>

        {/* Modal: Gerenciar Colunas Kanban */}
        <Modal
          isOpen={modalColunas && !colunaExcluir}
          onClose={() => { if (!busy) setModalColunas(false) }}
          title="Gerenciar Colunas do Kanban"
        >
          <div className="space-y-6">
            <form onSubmit={handleCriarColuna} className="flex items-end gap-2">
              <div className="flex-1">
                <Input
                  label="Nova Coluna Customizada"
                  placeholder="Ex: Em Revisão, Aguardando Cliente"
                  value={nomeNovaColuna}
                  onChange={e => setNomeNovaColuna(e.target.value)}
                  maxLength={50}
                />
              </div>
              <Button type="submit" variant="primary" size="md" isLoading={busy} disabled={!nomeNovaColuna.trim()}>
                Criar
              </Button>
            </form>

            <div className="space-y-2">
              <h4 className="text-xs font-semibold uppercase text-muted-foreground">Colunas Existentes</h4>
              <ul className="divide-y divide-border rounded-lg border border-border">
                {[...colunas].sort((a, b) => a.ordem - b.ordem).map((col, idx, arr) => (
                  <li key={col.id} className="flex items-center justify-between gap-2 p-3 text-sm">
                    {colunaEditandoId === col.id ? (
                      <div className="flex flex-1 items-center gap-2">
                        <Input
                          aria-label={`Novo nome para ${col.nome}`}
                          value={nomeEditandoColuna}
                          onChange={e => setNomeEditandoColuna(e.target.value)}
                          maxLength={50}
                          className="py-1.5"
                        />
                        <Button size="sm" variant="primary" disabled={busy || !nomeEditandoColuna.trim()} onClick={() => handleRenomearColuna(col.id)}>
                          <Check className="h-3.5 w-3.5" aria-hidden="true" />
                        </Button>
                        <Button size="sm" variant="ghost" disabled={busy} onClick={() => { setColunaEditandoId(null); setNomeEditandoColuna('') }}>
                          <X className="h-3.5 w-3.5" aria-hidden="true" />
                        </Button>
                      </div>
                    ) : (
                      <>
                        <span className="font-medium text-foreground flex items-center gap-2">
                          {col.nome}
                          {col.essencial && (
                            <span className="text-[10px] px-2 py-0.5 rounded bg-secondary text-muted-foreground font-mono">
                              Essencial (Fixa)
                            </span>
                          )}
                        </span>
                        <div className="flex items-center gap-1">
                          <Button
                            size="sm"
                            variant="ghost"
                            aria-label={`Mover ${col.nome} para cima`}
                            disabled={busy || idx === 0}
                            onClick={() => handleMoverOrdemColuna(idx, -1)}
                          >
                            <ArrowUp className="h-3.5 w-3.5" aria-hidden="true" />
                          </Button>
                          <Button
                            size="sm"
                            variant="ghost"
                            aria-label={`Mover ${col.nome} para baixo`}
                            disabled={busy || idx === arr.length - 1}
                            onClick={() => handleMoverOrdemColuna(idx, 1)}
                          >
                            <ArrowDown className="h-3.5 w-3.5" aria-hidden="true" />
                          </Button>
                          {!col.essencial && (
                            <>
                              <Button
                                size="sm"
                                variant="ghost"
                                aria-label={`Renomear ${col.nome}`}
                                disabled={busy}
                                onClick={() => { setColunaEditandoId(col.id); setNomeEditandoColuna(col.nome) }}
                              >
                                <Pencil className="h-3.5 w-3.5" aria-hidden="true" />
                              </Button>
                              <Button
                                size="sm"
                                variant="destructiveSoft"
                                disabled={busy}
                                onClick={() => setColunaExcluir(col)}
                              >
                                Excluir
                              </Button>
                            </>
                          )}
                        </div>
                      </>
                    )}
                  </li>
                ))}
              </ul>
            </div>
          </div>
        </Modal>

        {/* ConfirmModal: Excluir Coluna */}
        <ConfirmModal
          isOpen={Boolean(colunaExcluir)}
          onClose={() => { if (!busy) setColunaExcluir(null) }}
          onConfirm={handleExcluirColuna}
          title={`Excluir Coluna "${colunaExcluir?.nome}"?`}
          message="Os serviços atualmente nesta coluna serão automaticamente transferidos para a coluna 'Pendente'."
          confirmLabel="Excluir Coluna"
          variant="danger"
          isLoading={busy}
        />
      </div>
    </DashboardLayout>
  )
}
