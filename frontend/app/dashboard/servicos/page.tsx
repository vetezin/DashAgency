'use client'

import { useLayoutEffect, useRef, useState, type KeyboardEvent } from 'react'
import { useUsuarioAtual } from '@/components/auth/dashboard-auth-guard'
import { ContentCard } from '@/components/dashboard/cards'
import { DashboardLayout } from '@/components/dashboard/layout'
import { Button } from '@/components/dashboard/buttons'
import { DataTable, StatusBadge } from '@/components/dashboard/data-table'
import { FilterBar } from '@/components/dashboard/filters'
import { Input, Textarea } from '@/components/dashboard/form-elements'
import { ValidatedForm } from '@/components/dashboard/validated-form'
import { Modal, ConfirmModal } from '@/components/dashboard/modal'
import { LoadingState, ErrorState } from '@/components/dashboard/ui-states'
import { useBuscaDigitada, useListaPaginada } from '@/components/dashboard/use-lista-paginada'
import { currencyToNumber, formatCurrency, maskCurrency } from '@/lib/masks'
import { listarServicos, criarServico, atualizarServico, alterarStatusServico, type Servico, type DadosServico } from '@/lib/servicos'

function decimalDoValorMascarado(valor: string): string {
  const digitos = valor.replace(/\D/g, '')
  if (!digitos) return '0.00'
  const inteiro = digitos.slice(0, -2) || '0'
  const fracao = digitos.slice(-2).padStart(2, '0')
  return `${inteiro}.${fracao}`
}

const vazio: DadosServico = { nome: '', descricao: '', preco_base: '0', ativo: true }

function conterFoco(event: KeyboardEvent<HTMLDivElement>) {
  if (event.key !== 'Tab') return
  const campos = event.currentTarget.querySelectorAll<HTMLElement>('input:not(:disabled), textarea:not(:disabled), button:not(:disabled), [tabindex="0"]')
  const primeiro = campos[0], ultimo = campos[campos.length - 1]
  if (!primeiro) { event.preventDefault(); event.currentTarget.focus(); return }
  if (document.activeElement === event.currentTarget) { event.preventDefault(); (event.shiftKey ? ultimo : primeiro).focus(); return }
  if (event.shiftKey && document.activeElement === primeiro) { event.preventDefault(); ultimo?.focus() }
  else if (!event.shiftKey && document.activeElement === ultimo) { event.preventDefault(); primeiro?.focus() }
}

export default function ServicosPage() {
  const usuario = useUsuarioAtual()
  const editor = usuario?.perfil === 'proprietario' || usuario?.perfil === 'administrador'
  const [search, setSearch] = useState('')
  const [status, setStatus] = useState('todos')
  const [aberto, setAberto] = useState(false)
  const [editando, setEditando] = useState<Servico | null>(null)
  const [form, setForm] = useState<DadosServico>(vazio)
  const [erro, setErro] = useState<string | null>(null)
  const [alvoStatus, setAlvoStatus] = useState<Servico | null>(null)
  const [erroStatus, setErroStatus] = useState<string | null>(null)
  const [salvando, setSalvando] = useState(false)
  const gravando = useRef(false)
  const dialogo = useRef<HTMLDivElement | null>(null)
  const tituloLista = useRef<HTMLHeadingElement | null>(null)
  const retorno = useRef<'aguardar' | 'pronto' | null>(null)
  const resultadoAntes = useRef<unknown>(null)
  const busca = useBuscaDigitada(search)
  const { resultado, pagina, setPagina, isLoading, feedback, recarregar } = useListaPaginada<Servico>(
    pagina => listarServicos(busca, status, pagina), JSON.stringify([busca, status]),
  )

  const modalAberto = aberto || Boolean(alvoStatus)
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
  }, [modalAberto, salvando])

  useLayoutEffect(() => {
    if (modalAberto || salvando || !retorno.current) return
    if (isLoading) return
    // O hook agenda a recarga: só devolver após receber novo resultado ou erro.
    if (retorno.current === 'aguardar' && resultado === resultadoAntes.current) return
    tituloLista.current?.focus()
    retorno.current = null
  }, [modalAberto, salvando, isLoading, resultado, feedback])

  function abrir(servico: Servico | null = null) {
    if (!editor || gravando.current) return
    setEditando(servico)
    setForm(servico
      ? { nome: servico.nome, descricao: servico.descricao ?? '', preco_base: maskCurrency(String(Math.round(Number(servico.preco_base) * 100))), ativo: servico.ativo }
      : { ...vazio, preco_base: maskCurrency('0') })
    setErro(null)
    setAberto(true)
  }
  function fechar() {
    if (gravando.current) return
    setAberto(false)
    setAlvoStatus(null)
    retorno.current = 'pronto'
  }
  async function salvar() {
    if (!editor || gravando.current) return
    gravando.current = true
    setSalvando(true)
    setErro(null)
    try {
      const dados: DadosServico = {
        ...form,
        preco_base: decimalDoValorMascarado(form.preco_base),
        ativo: editando ? form.ativo : true,
      }
      if (editando) await atualizarServico(editando.id, dados)
      else await criarServico(dados)
      setAberto(false)
      resultadoAntes.current = resultado
      retorno.current = 'aguardar'
      await recarregar()
    } catch (error) {
      setErro(error instanceof Error ? error.message : 'Não foi possível salvar o serviço.')
    } finally { gravando.current = false; setSalvando(false) }
  }
  async function confirmarStatus() {
    if (!editor || !alvoStatus || gravando.current) return
    gravando.current = true
    setSalvando(true)
    setErroStatus(null)
    try {
      await alterarStatusServico(alvoStatus.id, !alvoStatus.ativo)
      setAlvoStatus(null)
      resultadoAntes.current = resultado
      retorno.current = 'aguardar'
      await recarregar()
    } catch (error) {
      setErroStatus(error instanceof Error ? error.message : 'Não foi possível alterar o status.')
    } finally { gravando.current = false; setSalvando(false) }
  }

  const columns = [
    { key: 'nome', label: 'Serviço', render: (servico: Servico) => <div className="max-w-sm break-words"><p className="font-medium">{servico.nome}</p><p className="whitespace-pre-wrap text-xs text-muted-foreground">{servico.descricao || 'Sem descrição'}</p></div> },
    { key: 'preco_base', label: 'Preço base', render: (servico: Servico) => formatCurrency(servico.preco_base) },
    { key: 'ativo', label: 'Status', render: (servico: Servico) => <StatusBadge status={servico.ativo ? 'ativo' : 'inativo'} label={servico.ativo ? 'Ativo' : 'Inativo'} /> },
    ...(editor ? [{ key: 'actions', label: 'Ações', render: (servico: Servico) => (
      <div className="flex flex-wrap gap-2">
        <Button variant="ghost" size="sm" disabled={salvando} onClick={() => abrir(servico)} aria-label={`Editar ${servico.nome}`}>Editar</Button>
        <Button variant="outline" size="sm" disabled={salvando} onClick={() => {
          setErroStatus(null); setAlvoStatus(servico)
        }} aria-label={`${servico.ativo ? 'Desativar' : 'Ativar'} ${servico.nome}`}>{servico.ativo ? 'Desativar' : 'Ativar'}</Button>
      </div>
    ) }] : []),
  ]

  return (
    <DashboardLayout title="Serviços" subtitle="Catálogo comercial da empresa">
      <h2 ref={tituloLista} id="servicos-listagem-titulo" tabIndex={-1} className="sr-only focus:not-sr-only focus:mb-4 focus:rounded-lg focus:p-2 focus:outline focus:outline-2 focus:outline-ring">Catálogo de serviços</h2>
      <ContentCard title="Serviços oferecidos" subtitle="Cadastro independente; não gera cobrança ou receita."
        action={editor ? { label: 'Novo serviço', onClick: () => abrir() } : undefined}>
        <FilterBar searchValue={search} onSearchChange={setSearch} searchPlaceholder="Buscar serviço"
          filters={[{ label: 'Status do serviço', value: status, onChange: setStatus, options: [
            { value: 'todos', label: 'Todos os status' }, { value: 'ativo', label: 'Ativos' }, { value: 'inativo', label: 'Inativos' },
          ] }]} />
        {isLoading ? <LoadingState message="Carregando serviços..." /> : feedback ? (
          <div role="alert"><ErrorState message={feedback} onRetry={() => void recarregar()} /></div>
        ) : <DataTable columns={columns} data={resultado.itens} keyExtractor={servico => servico.id}
          paginacao={{ pagina, tamanho: resultado.size, totalItens: resultado.total_itens, totalPaginas: resultado.total_paginas, onPageChange: setPagina }}
          emptyMessage={search || status !== 'todos' ? 'Nenhum serviço corresponde aos filtros.' : 'Nenhum serviço cadastrado.'} />}
      </ContentCard>
      {editor && <>
        <Modal isOpen={aberto} onClose={fechar} showCloseButton={false}>
          <div ref={dialogo} tabIndex={-1} role="dialog" aria-modal="true" aria-busy={salvando} aria-labelledby="servico-titulo" onKeyDown={conterFoco} className="max-h-[80vh] overflow-y-auto">
            <h2 id="servico-titulo" className="mb-4 text-lg font-semibold">{editando ? 'Editar serviço' : 'Novo serviço'}</h2>
            <ValidatedForm className="space-y-4" onSubmit={() => salvar()}>
              <Input autoFocus id="servico-nome" label="Nome" placeholder="Ex: Consultoria técnica" required minLength={2} maxLength={150} disabled={salvando} value={form.nome} onChange={event => setForm(current => ({ ...current, nome: event.target.value }))} />
              <Input id="servico-preco" label="Preço base (R$)" placeholder="R$ 0,00" inputMode="numeric" required disabled={salvando} value={form.preco_base} onChange={event => setForm(current => ({ ...current, preco_base: maskCurrency(event.target.value) }))} />
              <Textarea id="servico-descricao" label="Descrição (opcional)" placeholder="Descreva o serviço..." rows={3} disabled={salvando} value={form.descricao ?? ''} onChange={event => setForm(current => ({ ...current, descricao: event.target.value }))} />
              {erro && <p role="alert" className="text-sm text-destructive">{erro}</p>}
              <div className="flex flex-wrap justify-end gap-3 pt-2">
                <Button type="button" variant="outline" disabled={salvando} onClick={fechar}>Cancelar</Button>
                <Button type="submit" isLoading={salvando}>{editando ? 'Salvar alterações' : 'Criar serviço'}</Button>
              </div>
            </ValidatedForm>
          </div>
        </Modal>
        {alvoStatus && <div ref={dialogo} tabIndex={-1} role="dialog" aria-modal="true" aria-busy={salvando} aria-label="Confirmar status do serviço" onKeyDown={conterFoco}>
          <ConfirmModal isOpen onClose={fechar} onConfirm={() => void confirmarStatus()} title={alvoStatus.ativo ? 'Desativar serviço' : 'Ativar serviço'}
            message={`${alvoStatus.ativo ? 'Desativar' : 'Ativar'} ${alvoStatus.nome}? O histórico será preservado.${erroStatus ? ` ${erroStatus}` : ''}`}
            confirmLabel={alvoStatus.ativo ? 'Desativar' : 'Ativar'} isLoading={salvando} />
          {erroStatus && <p role="alert" className="sr-only">{erroStatus}</p>}
        </div>}
      </>}
    </DashboardLayout>
  )
}
