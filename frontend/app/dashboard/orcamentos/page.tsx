'use client'

import { LoadingState } from '@/components/dashboard/ui-states'

import { useBuscaDigitada, useListaPaginada } from '@/components/dashboard/use-lista-paginada'

import { useLayoutEffect, useMemo, useRef, useState, type KeyboardEvent } from 'react'
import { Pencil, Power, Trash2 } from 'lucide-react'
import { useRouter } from 'next/navigation'
import { listClientsCompletos, type Client } from '@/lib/clients'

import { ApiError } from '@/lib/api'
import { useUsuarioAtual } from '@/components/auth/dashboard-auth-guard'
import { formatDateBr, dataLocalHoje } from '@/lib/dates'
import {
  Orcamento,
  DetalheOrcamento,
  OrcamentoStatus,
  DadosOrcamento,
  orcamentoStatusOptions,
  criarOrcamento,
  excluirOrcamento,
  listarOrcamentos,
  atualizarOrcamento,
  carregarFormularioOrcamento,
  buscarOrcamento,
  totalServicos,
  converterOrcamento,
  aprovarOrcamento,
} from '@/lib/orcamentos'
import { type Servico } from '@/lib/servicos'
import { formatCurrency, maskCurrency } from '@/lib/masks'
import { Button } from '@/components/dashboard/buttons'
import { ContentCard } from '@/components/dashboard/cards'
import { DataTable, StatusBadge } from '@/components/dashboard/data-table'
import { FilterBar } from '@/components/dashboard/filters'
import { Input, Select, Textarea } from '@/components/dashboard/form-elements'
import { ValidatedForm } from '@/components/dashboard/validated-form'
import { DashboardLayout } from '@/components/dashboard/layout'
import { ConfirmModal, Modal } from '@/components/dashboard/modal'
import { EditorServicos, novoUidLinha, type LinhaServicoForm } from '@/components/dashboard/orcamento-servicos-form'

type OrcamentoForm = {
  descricao: string
  dataEmissao: string
  clienteId: string
  linhas: LinhaServicoForm[]
}

const emptyForm: OrcamentoForm = {
  descricao: '',
  dataEmissao: dataLocalHoje(),
  clienteId: '',
  linhas: [],
}

function statusParaBadge(status: OrcamentoStatus): 'ativo' | 'pendente' | 'cancelado' {
  if (status === 'aprovado') return 'ativo'
  if (status === 'reprovado') return 'cancelado'
  return 'pendente'
}

function mensagemErro(erro: unknown, padrao: string): string {
  if (erro instanceof ApiError) return erro.message
  if (erro instanceof Error) return erro.message
  return padrao
}

// Converte o valor mascarado (R$ 1.234,56) no decimal exato enviado ao backend.
function decimalDoValorMascarado(valor: string): string {
  const digitos = valor.replace(/\D/g, '')
  if (!digitos) return '0.00'
  const inteiro = digitos.slice(0, -2) || '0'
  const fracao = digitos.slice(-2).padStart(2, '0')
  return `${inteiro}.${fracao}`
}

// Mesmo padrão de foco aprovado na tela de serviços: prende o Tab dentro do diálogo e devolve o foco ao voltar.
function conterFoco(event: KeyboardEvent<HTMLDivElement>) {
  if (event.key !== 'Tab') return
  const campos = event.currentTarget.querySelectorAll<HTMLElement>('input:not(:disabled), textarea:not(:disabled), select:not(:disabled), button:not(:disabled), [tabindex="0"]')
  const primeiro = campos[0], ultimo = campos[campos.length - 1]
  if (!primeiro) { event.preventDefault(); event.currentTarget.focus(); return }
  if (document.activeElement === event.currentTarget) { event.preventDefault(); (event.shiftKey ? ultimo : primeiro).focus(); return }
  if (event.shiftKey && document.activeElement === primeiro) { event.preventDefault(); ultimo?.focus() }
  else if (!event.shiftKey && document.activeElement === ultimo) { event.preventDefault(); primeiro?.focus() }
}

export default function OrcamentosPage() {
  const router = useRouter()
  const [clientes, setClientes] = useState<Client[]>([])
  const [revisao, setRevisao] = useState<Orcamento | null>(null)
  const [detalheRevisao, setDetalheRevisao] = useState<DetalheOrcamento | null>(null)
  const [revisaoAberta, setRevisaoAberta] = useState(false)
  const [confirmacaoAberta, setConfirmacaoAberta] = useState(false)
  const [nomeProjeto, setNomeProjeto] = useState('')
  const [descricaoProjeto, setDescricaoProjeto] = useState('')
  const [valorFinalRevisao, setValorFinalRevisao] = useState('')
  const [erroRevisao, setErroRevisao] = useState<string | null>(null)
  const [sucesso, setSucesso] = useState<string | null>(null)
  const usuario = useUsuarioAtual()
  const editor = usuario?.perfil === 'proprietario' || usuario?.perfil === 'administrador'
  const empresa = usuario?.empresa ?? null
  const [search, setSearch] = useState('')
  const [status, setStatus] = useState('todos')
  const [dataInicio, setDataInicio] = useState('')
  const [dataFim, setDataFim] = useState('')
  const [changingStatus, setChangingStatus] = useState<number | null>(null)
  const mutacaoPendente = useRef(false)
  const periodoInvalido = Boolean(dataInicio && dataFim && dataFim < dataInicio)

  const [isSaving, setIsSaving] = useState(false)
  const [isDeleting, setIsDeleting] = useState(false)
  const [formError, setFormError] = useState<string | null>(null)
  const [erroCarga, setErroCarga] = useState<string | null>(null)
  const [carregandoFormulario, setCarregandoFormulario] = useState(false)
  const [editingOrcamento, setEditingOrcamento] = useState<Orcamento | null>(null)
  const [orcamentoToDelete, setOrcamentoToDelete] = useState<Orcamento | null>(null)
  const [isFormOpen, setIsFormOpen] = useState(false)
  const [form, setForm] = useState<OrcamentoForm>(emptyForm)
  const [catalogo, setCatalogo] = useState<Servico[]>([])

  const busca = useBuscaDigitada(search)
  const { resultado, pagina, setPagina, isLoading, feedback, setFeedback, recarregar } = useListaPaginada<Orcamento>(
    (pagina) => listarOrcamentos(busca, status, dataInicio, dataFim, pagina),
    JSON.stringify([busca, status, dataInicio, dataFim]),
  )
  const orcamentos = resultado.itens
  const consultaAtual = useRef(0)
  const recarregarAtual = useRef(recarregar)
  recarregarAtual.current = recarregar
  const dialogo = useRef<HTMLDivElement | null>(null)
  const tituloLista = useRef<HTMLHeadingElement | null>(null)
  const retorno = useRef<'aguardar' | 'pronto' | null>(null)
  const resultadoAntes = useRef<unknown>(null)

  const modalAberto = isFormOpen
  useLayoutEffect(() => {
    if (!modalAberto) return
    const recipiente = dialogo.current
    if (!recipiente) return
    // Mantém inclusive sidebar/header fora da navegação enquanto o diálogo estiver aberto.
    const bloqueados: HTMLElement[] = []
    let ramo: HTMLElement = recipiente
    while (ramo.parentElement && ramo !== document.body) {
      for (const irmao of Array.from(ramo.parentElement.children)) {
        if (irmao instanceof HTMLElement && irmao !== ramo && !irmao.inert) { irmao.inert = true; bloqueados.push(irmao) }
      }
      ramo = ramo.parentElement
    }
    function recuperarFoco(event: FocusEvent) {
      if (!recipiente!.contains(event.target as Node)) recipiente!.focus()
    }
    recipiente.focus()
    document.addEventListener('focusin', recuperarFoco)
    return () => {
      document.removeEventListener('focusin', recuperarFoco)
      bloqueados.forEach(elemento => { elemento.inert = false })
    }
  }, [modalAberto, isSaving])

  useLayoutEffect(() => {
    if (modalAberto || isSaving || !retorno.current) return
    if (isLoading) return
    // O hook agenda a recarga: só devolver o foco após receber novo resultado ou erro.
    if (retorno.current === 'aguardar' && resultado === resultadoAntes.current) return
    tituloLista.current?.focus()
    retorno.current = null
  }, [modalAberto, isSaving, isLoading, resultado, feedback])

  const somenteLeitura = !editor || editingOrcamento?.status === 'aprovado'
  const composicaoOriginal = (editingOrcamento?.servicos?.length ?? 0) > 0
  const totalEstimado = useMemo(() => {
    if (!form.linhas.length) return null
    try { return totalServicos(form.linhas) } catch { return null }
  }, [form.linhas])

  // Catálogo e detalhe chegam juntos: erro em qualquer um impede abrir o formulário incompleto.
  const carregarEFormulario = async (orcamento: Orcamento | null) => {
    mutacaoPendente.current = true
    setErroCarga(null)
    setCarregandoFormulario(true)
    try {
      const [{ orcamento: detalhe, catalogo: itens }, clientesDisponiveis] = await Promise.all([carregarFormularioOrcamento(orcamento?.id), listClientsCompletos('', 'todos')])
      setClientes(clientesDisponiveis)
      setCatalogo(itens)
      if (!detalhe) {
        setEditingOrcamento(null)
        setForm({ ...emptyForm, dataEmissao: dataLocalHoje() })
      } else {
        setEditingOrcamento(detalhe)
        setForm({
          descricao: detalhe.descricao,
          dataEmissao: detalhe.data_emissao,
          clienteId: String(detalhe.cliente_id),
          linhas: detalhe.servicos.map((item) => ({
            uid: novoUidLinha(),
            id: item.id,
            servico_id: item.servico_id,
            descricao: item.descricao,
            quantidade: String(item.quantidade),
            valor_unitario: String(item.valor_unitario),
          })),
        })
      }
      setFormError(null)
      setIsFormOpen(true)
    } catch (erro) {
      setErroCarga(mensagemErro(erro, 'Não foi possível carregar os dados do orçamento.'))
    } finally {
      mutacaoPendente.current = false
      setCarregandoFormulario(false)
    }
  }

  const openCreate = () => {
    if (!editor || mutacaoPendente.current || carregandoFormulario) return
    setSucesso(null)
    void carregarEFormulario(null)
  }

  const openEdit = (orcamento: Orcamento) => {
    if (mutacaoPendente.current || carregandoFormulario) return
    setSucesso(null)
    void carregarEFormulario(orcamento)
  }

  const fecharFormulario = () => {
    if (mutacaoPendente.current) return
    setIsFormOpen(false)
    setEditingOrcamento(null)
    retorno.current = 'pronto'
  }

  const handleSubmit = async () => {
    if (somenteLeitura || mutacaoPendente.current) return
    if (!empresa) {
      setFormError('Aguarde a empresa autorizada.')
      return
    }
    const descricao = form.descricao.trim()
    if (descricao.length < 2 || descricao.length > 200) {
      setFormError('Informe uma descrição entre 2 e 200 caracteres.')
      return
    }
    if (!form.dataEmissao || !form.clienteId) {
      setFormError('Informe a emissão e selecione um cliente.')
      return
    }

    const payload: DadosOrcamento = {
      descricao,
      data_emissao: form.dataEmissao,
      cliente_id: Number(form.clienteId),
      status: editingOrcamento ? editingOrcamento.status : 'pendente',
    }
    if (form.linhas.length > 0) {
      payload.servicos = form.linhas
    } else {
      if (!editingOrcamento) {
        setFormError('Acrescente pelo menos um serviço ao orçamento.')
        return
      }
      if (composicaoOriginal) {
        setFormError('Mantenha ao menos um serviço: o orçamento já possui composição registrada.')
        return
      }
      // Legado sem composicao: preserva o valor final já negociado.
      if (editingOrcamento) {
        payload.valor_final = editingOrcamento.valor_final
      }
    }

    mutacaoPendente.current = true
    setIsSaving(true)
    try {
      if (editingOrcamento) {
        await atualizarOrcamento(editingOrcamento.id, payload)
      } else {
        await criarOrcamento(payload)
      }
      setIsFormOpen(false)
      setEditingOrcamento(null)
      setFeedback(null)
      resultadoAntes.current = resultado
      retorno.current = 'aguardar'
      await recarregarAtual.current()
    } catch (error) {
      setFormError(mensagemErro(error, 'Não foi possível salvar o orçamento.'))
    } finally {
      mutacaoPendente.current = false
      setIsSaving(false)
    }
  }

  const abrirRevisao = async (orcamento: Orcamento) => {
    if (mutacaoPendente.current || carregandoFormulario) return
    mutacaoPendente.current = true
    setErroRevisao(null)
    setSucesso(null)
    try {
      const [detalhe, clientesDisponiveis] = await Promise.all([buscarOrcamento(orcamento.id), listClientsCompletos('', 'todos')])
      setClientes(clientesDisponiveis)
      setRevisao(orcamento)
      setDetalheRevisao(detalhe)
      setNomeProjeto(orcamento.descricao.slice(0, 120))
      setDescricaoProjeto(orcamento.descricao)
      setValorFinalRevisao(maskCurrency(orcamento.status === 'pendente' ? orcamento.valor_sugerido : orcamento.valor_final))
      setRevisaoAberta(true)
    } catch (erro) {
      setErroCarga(mensagemErro(erro, 'Não foi possível carregar a revisão.'))
    } finally {
      mutacaoPendente.current = false
    }
  }

  const fecharRevisao = () => {
    if (mutacaoPendente.current || confirmacaoAberta) return
    setRevisaoAberta(false)
    setRevisao(null)
    setDetalheRevisao(null)
    setErroRevisao(null)
  }

  const validarRevisao = (): boolean => {
    const nome = nomeProjeto.trim()
    if (nome.length < 2 || nome.length > 120) {
      setErroRevisao('Informe um nome entre 2 e 120 caracteres.')
      return false
    }
    if (revisao?.status === 'pendente') {
      const digitos = valorFinalRevisao.replace(/\D/g, '')
      if (!digitos || Number(digitos) === 0) {
        setErroRevisao('Informe um valor final válido.')
        return false
      }
    }
    setErroRevisao(null)
    return true
  }

  const executarAprovacao = async () => {
    if (!revisao || !detalheRevisao || mutacaoPendente.current) return
    mutacaoPendente.current = true
    setIsSaving(true)
    const pendente = revisao.status === 'pendente'
    try {
      if (pendente) {
        await aprovarOrcamento(revisao.id, { nome: nomeProjeto, descricao: descricaoProjeto, valor_final: decimalDoValorMascarado(valorFinalRevisao) })
      } else {
        await converterOrcamento(revisao.id, { nome: nomeProjeto, descricao: descricaoProjeto })
      }
      setConfirmacaoAberta(false)
      setRevisaoAberta(false)
      setRevisao(null)
      setDetalheRevisao(null)
      setErroRevisao(null)
      setSucesso(pendente ? 'Orçamento aprovado e projeto criado.' : 'Projeto criado.')
      resultadoAntes.current = resultado
      retorno.current = 'aguardar'
      await recarregarAtual.current()
    } catch (erro) {
      setConfirmacaoAberta(false)
      setErroRevisao(mensagemErro(erro, 'Não foi possível concluir a operação.'))
    } finally {
      mutacaoPendente.current = false
      setIsSaving(false)
    }
  }

  const handleDelete = async () => {
    if (!editor || !orcamentoToDelete || orcamentoToDelete.status === 'aprovado' || orcamentoToDelete.projeto_id || mutacaoPendente.current) return
    mutacaoPendente.current = true
    setIsDeleting(true)
    try {
      await excluirOrcamento(orcamentoToDelete.id)
      await recarregar()
      setFeedback(null)
    } catch (error) {
      setFeedback(mensagemErro(error, 'Não foi possível excluir o orçamento.'))
    } finally {
      setOrcamentoToDelete(null)
      mutacaoPendente.current = false
      setIsDeleting(false)
    }
  }

  const columns = [
    {
      key: 'descricao',
      label: 'Descrição',
      render: (orcamento: Orcamento) => (
        <div>
          <p className="font-medium">{orcamento.descricao}</p>
        </div>
      ),
    },
    {
      key: 'valor_final',
      label: 'Valor final',
      render: (orcamento: Orcamento) => (
        <span className="font-medium">{formatCurrency(orcamento.valor_final)}</span>
      ),
    },
    {
      key: 'status',
      label: 'Status',
      render: (orcamento: Orcamento) => (
        <StatusBadge
          status={statusParaBadge(orcamento.status)}
          label={orcamentoStatusOptions.find((opcao) => opcao.value === orcamento.status)?.label ?? orcamento.status}
        />
      ),
    },
    {
      key: 'data_emissao',
      label: 'Emissão',
      render: (orcamento: Orcamento) => formatDateBr(orcamento.data_emissao),
    },
    {
      key: 'valor_sugerido',
      label: 'Valor sugerido',
      render: (orcamento: Orcamento) => formatCurrency(orcamento.valor_sugerido),
    },
    {
      key: 'criado_em',
      label: 'Criado em',
      render: (orcamento: Orcamento) => {
        if (!orcamento.criado_em) return <span>-</span>
        return new Date(orcamento.criado_em).toLocaleDateString('pt-BR')
      },
    },
    ...[{
      key: 'actions',
      label: 'Ações',
      className: 'text-right',
      render: (orcamento: Orcamento) => (
        <div className="flex justify-end gap-2">
          {orcamento.projeto_id ? <Button size="sm" onClick={(event) => { event.stopPropagation(); router.push(`/dashboard/projetos/${orcamento.projeto_id}/editar`) }}>Ver projeto</Button>
            : orcamento.status === 'aprovado' && <Button size="sm" onClick={(event) => { event.stopPropagation(); void abrirRevisao(orcamento) }}>Gerar projeto</Button>}
          {editor && orcamento.status === 'pendente' && <Button
            variant="outline"
            size="sm"
            disabled={carregandoFormulario || isSaving || isDeleting}
            leadingIcon={<Power className="h-3.5 w-3.5" aria-hidden="true" />}
            onClick={(event) => {
              event.stopPropagation()
              void abrirRevisao(orcamento)
            }}
          >
            Aprovar
          </Button>}
          <Button
            variant="ghost"
            size="sm"
            disabled={carregandoFormulario}
            leadingIcon={<Pencil className="h-3.5 w-3.5" aria-hidden="true" />}
            onClick={(event) => {
              event.stopPropagation()
              openEdit(orcamento)
            }}
          >
            {!editor || orcamento.status === 'aprovado' ? 'Visualizar' : 'Editar'}
          </Button>
          {editor && orcamento.status !== 'aprovado' && !orcamento.projeto_id && <Button
            variant="destructiveSoft"
            size="sm"
            disabled={carregandoFormulario}
            leadingIcon={<Trash2 className="h-3.5 w-3.5" aria-hidden="true" />}
            onClick={(event) => {
              event.stopPropagation()
              setOrcamentoToDelete(orcamento)
            }}
          >
            Excluir
          </Button>}
        </div>
      ),
    }],
  ]

  return (
    <DashboardLayout title="Orçamentos" subtitle="Propostas comerciais e negociações">
      <h2 ref={tituloLista} id="orcamentos-listagem-titulo" tabIndex={-1} className="sr-only">Lista de orçamentos</h2>
      <ContentCard
        title="Orçamentos comerciais"
        subtitle="Gerencie propostas e seus valores negociados."
        action={editor ? { label: 'Novo orçamento', onClick: openCreate } : undefined}
      >
        <FilterBar
          searchValue={search}
          onSearchChange={setSearch}
          searchPlaceholder="Buscar por descrição"
          filters={[
            {
              label: 'Status do orçamento',
              value: status,
              onChange: setStatus,
              options: [
                { value: 'todos', label: 'Todos os status' },
                ...orcamentoStatusOptions,
              ],
            },
          ]}
        />

        <div className="mb-4 grid grid-cols-1 gap-4 sm:grid-cols-2">
          <Input label="Emissão de" type="date" value={dataInicio} onChange={(event) => setDataInicio(event.target.value)} />
          <Input label="Emissão até" type="date" value={dataFim} onChange={(event) => setDataFim(event.target.value)} />
        </div>
        {periodoInvalido && <p role="alert" className="mb-4 text-sm text-destructive">O fim do período não pode ser anterior ao início.</p>}

        {feedback && (
          <div role="alert" className="mb-4 rounded-lg border border-destructive/30 bg-destructive/10 px-4 py-3 text-sm text-destructive">
            {feedback}
          </div>
        )}

        {erroCarga && (
          <div role="alert" className="mb-4 rounded-lg border border-destructive/30 bg-destructive/10 px-4 py-3 text-sm text-destructive">
            {erroCarga}
          </div>
        )}

        {sucesso && (
          <div role="status" className="mb-4 rounded-lg border border-success/30 bg-success/10 px-4 py-3 text-sm text-success">
            {sucesso}
          </div>
        )}

        {carregandoFormulario && (
          <p role="status" aria-live="polite" className="mb-4 text-sm text-muted-foreground">Carregando orçamento e catálogo de serviços...</p>
        )}

        {isLoading ? (
          <LoadingState message="Carregando orçamentos..." />
        ) : (
          <DataTable
            paginacao={{ pagina, tamanho: resultado.size, totalItens: resultado.total_itens, totalPaginas: resultado.total_paginas, onPageChange: setPagina }}
            columns={columns}
            data={orcamentos}
            keyExtractor={(orcamento) => orcamento.id}
            onRowClick={openEdit}
            emptyMessage={search || status !== 'todos' || dataInicio || dataFim
              ? 'Nenhum orçamento corresponde aos filtros.'
              : 'Nenhum orçamento cadastrado.'}
          />
        )}
      </ContentCard>

      {(
        <Modal
          isOpen={isFormOpen}
          onClose={fecharFormulario}
          showCloseButton={false}
          size="4xl"
        >
          <div ref={dialogo} tabIndex={-1} role="dialog" aria-modal="true" aria-busy={isSaving} aria-labelledby="orcamento-dialogo-titulo" onKeyDown={conterFoco} className="max-h-[80vh] overflow-y-auto">
            <h2 id="orcamento-dialogo-titulo" className="mb-4 text-lg font-semibold">{somenteLeitura ? 'Visualizar orçamento' : editingOrcamento ? 'Editar orçamento' : 'Novo orçamento'}</h2>
            <ValidatedForm className="space-y-4" onSubmit={() => handleSubmit()}>
              <Select id="orcamento-cliente" label="Cliente" value={form.clienteId} disabled={isSaving || somenteLeitura} required
                options={[{ value: '', label: 'Selecione um cliente' }, ...clientes.map(cliente => ({ value: String(cliente.id), label: cliente.nome }))]}
                onChange={(event) => { setForm((current) => ({ ...current, clienteId: event.target.value })); setFormError(null) }} />
              <Input id="orcamento-emissao" label="Data do orçamento" type="date" value={form.dataEmissao} required disabled={isSaving || somenteLeitura}
                onChange={(event) => { setForm((current) => ({ ...current, dataEmissao: event.target.value })); setFormError(null) }} />
              <Input
                id="orcamento-descricao"
                maxLength={200}
                label="Descrição"
                placeholder="Ex: Desenvolvimento de site institucional"
                value={form.descricao}
                disabled={isSaving || somenteLeitura}
                onChange={(event) => {
                  setForm((current) => ({ ...current, descricao: event.target.value }))
                  setFormError(null)
                }}
                error={formError && form.descricao.trim().length < 2 ? formError : undefined}
                required
              />

              <EditorServicos
                linhas={form.linhas}
                catalogo={catalogo}
                desabilitado={isSaving || somenteLeitura}
                onChange={(linhas) => {
                  setForm((current) => ({ ...current, linhas }))
                  setFormError(null)
                }}
              />

              {form.linhas.length > 0 && (
                <div className="flex items-center justify-between rounded-lg border border-border bg-secondary/30 px-4 py-3">
                  <span className="text-sm text-muted-foreground">Total estimado</span>
                  <span className="text-lg font-semibold tabular-nums text-foreground">{totalEstimado ? formatCurrency(totalEstimado) : '—'}</span>
                </div>
              )}
              <p className="text-xs text-muted-foreground">
                Quantidade até 3 casas decimais e valor unitário até 2, com total entre R$ 0,01 e R$ 9.999.999.999,99. O valor persistido é recalculado pelo servidor.
              </p>

              {formError && <p role="alert" className="text-sm text-destructive">{formError}</p>}

              <div className="flex flex-wrap justify-end gap-3 pt-2">
                <Button type="button" variant="outline" disabled={isSaving} onClick={fecharFormulario}>
                  Cancelar
                </Button>
                {!somenteLeitura && <Button type="submit" isLoading={isSaving} disabled={!empresa || isDeleting || changingStatus !== null}>
                  {editingOrcamento ? 'Salvar alterações' : 'Criar orçamento'}
                </Button>}
              </div>
            </ValidatedForm>
          </div>
        </Modal>
      )}

      <Modal isOpen={revisaoAberta} onClose={fecharRevisao} title="Revisar orçamento" size="2xl">
        <div className="space-y-4">
          {revisao && detalheRevisao && (
            <>
              <p className="text-sm text-muted-foreground">Cliente: {clientes.find((cliente) => cliente.id === revisao.cliente_id)?.nome ?? revisao.cliente_id}</p>
              <div className="overflow-x-auto rounded-xl border border-border">
                <table className="min-w-full divide-y divide-border text-sm">
                  <thead className="bg-secondary/30 text-left text-xs font-semibold uppercase tracking-wide text-muted-foreground">
                    <tr>
                      <th scope="col" className="px-3 py-2">Serviço</th>
                      <th scope="col" className="px-3 py-2">Quantidade</th>
                      <th scope="col" className="px-3 py-2">Valor unitário</th>
                      <th scope="col" className="px-3 py-2">Subtotal</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-border">
                    {detalheRevisao.servicos.map((servico) => (
                      <tr key={servico.id}>
                        <td className="px-3 py-2">{servico.descricao}</td>
                        <td className="px-3 py-2">{servico.quantidade}</td>
                        <td className="px-3 py-2">{formatCurrency(servico.valor_unitario)}</td>
                        <td className="px-3 py-2">{formatCurrency(servico.subtotal)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
              <div className="flex items-center justify-between rounded-lg border border-border bg-secondary/30 px-4 py-3">
                <span className="text-sm text-muted-foreground">Total sugerido</span>
                <span className="text-lg font-semibold tabular-nums text-foreground">{formatCurrency(revisao.valor_sugerido)}</span>
              </div>
              {revisao.status === 'pendente' ? (
                <Input id="revisao-valor-final" label="Valor final" placeholder="R$ 0,00" inputMode="numeric" value={valorFinalRevisao} disabled={isSaving}
                  onChange={(event) => { setValorFinalRevisao(maskCurrency(event.target.value)); setErroRevisao(null) }} />
              ) : (
                <p className="text-sm text-foreground">Valor final: {formatCurrency(revisao.valor_final)}</p>
              )}
              <Input id="revisao-nome-projeto" label="Nome do projeto" placeholder="Ex: Site institucional" value={nomeProjeto} maxLength={120} required disabled={isSaving}
                onChange={(event) => { setNomeProjeto(event.target.value); setErroRevisao(null) }} />
              <Textarea id="revisao-descricao-projeto" label="Descrição do projeto" placeholder="Descreva os objetivos e escopo do projeto..." value={descricaoProjeto} maxLength={2000} disabled={isSaving}
                onChange={(event) => { setDescricaoProjeto(event.target.value); setErroRevisao(null) }} />
              {erroRevisao && <p role="alert" className="text-sm text-destructive">{erroRevisao}</p>}
              <div className="flex flex-wrap justify-end gap-3 pt-2">
                <Button type="button" variant="outline" disabled={isSaving} onClick={fecharRevisao}>Cancelar</Button>
                <Button type="button" isLoading={isSaving} disabled={isSaving} onClick={() => { if (validarRevisao()) setConfirmacaoAberta(true) }}>
                  Confirmar
                </Button>
              </div>
            </>
          )}
        </div>
      </Modal>
      {revisao && (
      <ConfirmModal
        isOpen={confirmacaoAberta}
        onClose={() => { if (!isSaving) setConfirmacaoAberta(false) }}
        onConfirm={() => void executarAprovacao()}
        title={revisao?.status === 'pendente' ? 'Aprovar orçamento' : 'Gerar projeto'}
        message="Após a aprovação, este orçamento não poderá mais ser editado. Um projeto será criado com as informações confirmadas e ficará disponível na aba “Projetos”."
        confirmLabel={revisao?.status === 'pendente' ? 'Aprovar e criar projeto' : 'Gerar projeto'}
        isLoading={isSaving}
      />
      )}
      {editor && (
        <ConfirmModal
          isOpen={Boolean(orcamentoToDelete)}
          onClose={() => setOrcamentoToDelete(null)}
          onConfirm={() => void handleDelete()}
          title="Excluir orçamento"
          message={`Deseja excluir ${orcamentoToDelete?.descricao ?? 'este orçamento'}? Orçamentos com receitas ou parcelas vinculadas não podem ser excluídos.`}
          confirmLabel="Excluir"
          variant="danger"
          isLoading={isDeleting}
        />
      )}
    </DashboardLayout>
  )
}
