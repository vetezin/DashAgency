import { type Pagina, carregarTodasPaginas } from './pagination'
import { apiRequest } from './api'
import type { Project } from './projects'
import { listarServicosCompletos, type Servico } from './servicos'

export type ItemOrcamento = {
  id?: number
  servico_id: number
  descricao: string
  quantidade: string
  valor_unitario: string
}
export type OrcamentoServico = ItemOrcamento & { id: number; ordem: number; subtotal: string }
export type DetalheOrcamento = Orcamento & { servicos: OrcamentoServico[] }

// Inteiros escalados: produto em milésimos de centavo, HALF_UP antes de somar.
function decimalEscalado(valor: string, inteiros: number, casas: number, positivo = false): bigint {
  const texto = String(valor).trim().replace(',', '.')
  if (!new RegExp(`^\\d{1,${inteiros}}(\\.\\d{1,${casas}})?$`).test(texto)) throw new Error(`Informe decimal com até ${inteiros} inteiros e ${casas} casas, sem separador de milhar.`)
  const [parte, fracao = ''] = texto.split('.')
  const escalado = BigInt(parte + fracao.padEnd(casas, '0'))
  if (positivo && escalado === BigInt(0)) throw new Error('Quantidade deve ser maior que zero.')
  return escalado
}
function formatarCentavos(valor: bigint): string {
  const texto = valor.toString().padStart(3, '0')
  return `${texto.slice(0, -2)}.${texto.slice(-2)}`
}
function centavosItem(item: ItemOrcamento): bigint {
  return (decimalEscalado(item.quantidade, 9, 3, true) * decimalEscalado(item.valor_unitario, 10, 2) + BigInt(500)) / BigInt(1000)
}
export function subtotalServico(item: ItemOrcamento): string { return formatarCentavos(centavosItem(item)) }
export function centavosTotalServicos(itens: ItemOrcamento[]): bigint {
  return itens.reduce((total, item) => total + centavosItem(item), BigInt(0))
}
export function totalServicos(itens: ItemOrcamento[]): string { return formatarCentavos(centavosTotalServicos(itens)) }
// Limites do backend: 0,01 a 9999999999,99 em centavos.
const TOTAL_MINIMO = BigInt(1)
const TOTAL_MAXIMO = BigInt('999999999999')
function mensagemErro(erro: unknown): string { return erro instanceof Error ? erro.message : 'Valor inválido.' }
export function errosItemServico(item: ItemOrcamento): { descricao?: string; quantidade?: string; valorUnitario?: string } {
  const erros: { descricao?: string; quantidade?: string; valorUnitario?: string } = {}
  const descricao = String(item.descricao ?? '').trim()
  if (descricao.length < 2 || descricao.length > 200) erros.descricao = 'Informe uma descrição do serviço entre 2 e 200 caracteres.'
  try { decimalEscalado(item.quantidade, 9, 3, true) } catch (erro) { erros.quantidade = mensagemErro(erro) }
  try { decimalEscalado(item.valor_unitario, 10, 2) } catch (erro) { erros.valorUnitario = mensagemErro(erro) }
  return erros
}
export function novoItemServico(servico: Servico): ItemOrcamento {
  if (!servico.ativo) throw new Error('Somente serviços ativos podem ser acrescentados.')
  return { servico_id: servico.id, descricao: `${servico.nome}${servico.descricao?.trim() ? ` — ${servico.descricao.trim()}` : ''}`.slice(0, 200), quantidade: '1', valor_unitario: String(servico.preco_base) }
}
export async function carregarFormularioOrcamento(id?: number): Promise<{ orcamento: DetalheOrcamento | null; catalogo: Servico[] }> {
  const [orcamento, catalogo] = await Promise.all([id === undefined ? Promise.resolve(null) : buscarOrcamento(id), listarServicosCompletos('', 'ativo')])
  if (orcamento && !Array.isArray(orcamento.servicos)) throw new Error('Detalhe sem composição. Recarregue antes de editar.')
  return { orcamento, catalogo }
}
function normalizarDados(dados: DadosOrcamento, criacao: boolean): DadosOrcamento {
  const descricao = dados.descricao.trim()
  if (descricao.length < 2 || descricao.length > 200) throw new Error('Informe uma descrição entre 2 e 200 caracteres.')
  if (!dados.data_emissao) throw new Error('Informe a emissão.')
  if (!Number.isSafeInteger(dados.cliente_id) || dados.cliente_id <= 0) throw new Error('Selecione um cliente.')
  if (!orcamentoStatusOptions.some(opcao => opcao.value === dados.status)) throw new Error('Status inválido.')
  const valorFinal = dados.valor_final === undefined ? undefined : formatarCentavos(decimalEscalado(String(dados.valor_final), 10, 2))
  if (valorFinal !== undefined && (decimalEscalado(valorFinal, 10, 2) < TOTAL_MINIMO || decimalEscalado(valorFinal, 10, 2) > TOTAL_MAXIMO)) throw new Error('Valor final deve ficar entre 0,01 e 9999999999,99.')
  const base = { descricao, cliente_id: dados.cliente_id, data_emissao: dados.data_emissao, status: dados.status, ...(valorFinal === undefined ? {} : { valor_final: valorFinal }) }
  if (dados.servicos !== undefined) {
    if (!Array.isArray(dados.servicos) || !dados.servicos.length) throw new Error('Acrescente pelo menos um serviço.')
    const ids = new Set<number>()
    const servicos = dados.servicos.map(item => {
      if (!Number.isSafeInteger(item.servico_id) || item.servico_id <= 0) throw new Error('Selecione um serviço válido.')
      if (item.id !== undefined) {
        if (!Number.isSafeInteger(item.id) || item.id <= 0 || ids.has(item.id)) throw new Error('Identificador de linha inválido ou repetido.')
        ids.add(item.id)
      }
      const descricao = String(item.descricao ?? '').trim()
      if (descricao.length < 2 || descricao.length > 200) throw new Error('Descrição do serviço deve ter entre 2 e 200 caracteres.')
      const erros = errosItemServico(item)
      if (erros.quantidade) throw new Error(erros.quantidade)
      if (erros.valorUnitario) throw new Error(erros.valorUnitario)
      return { ...(item.id === undefined ? {} : { id: item.id }), servico_id: item.servico_id, descricao, quantidade: String(item.quantidade).trim().replace(',', '.'), valor_unitario: String(item.valor_unitario).trim().replace(',', '.') }
    })
    const total = centavosTotalServicos(servicos)
    if (total < TOTAL_MINIMO || total > TOTAL_MAXIMO) throw new Error('Total deve ficar entre 0,01 e 9999999999,99.')
    return { ...base, valor_final: valorFinal ?? formatarCentavos(total), servicos }
  }
  if (criacao) throw new Error('Acrescente pelo menos um serviço.')
  if (valorFinal === undefined) throw new Error('Informe o valor final.')
  return { ...base, valor_final: valorFinal }
}

export type OrcamentoStatus = 'pendente' | 'aprovado' | 'reprovado'

export type Orcamento = {
  id: number
  empresa_id: number
  descricao: string
  cliente_id: number
  projeto_id: number | null
  valor_sugerido: string
  valor_final: string
  status: OrcamentoStatus
  data_emissao: string
  criado_em: string | null
  atualizado_em: string | null
  servicos?: OrcamentoServico[]
}

export type DadosOrcamento = {
  descricao: string
  cliente_id: number
  valor_final?: string | number
  servicos?: ItemOrcamento[]
  status: OrcamentoStatus
  data_emissao: string
}

export const orcamentoStatusOptions: Array<{ value: OrcamentoStatus; label: string }> = [
  { value: 'pendente', label: 'Pendente' },
  { value: 'aprovado', label: 'Aprovado' },
  { value: 'reprovado', label: 'Reprovado' },
]

export function buscarOrcamento(id: number): Promise<DetalheOrcamento> {
  return apiRequest<DetalheOrcamento>(`/orcamentos/${id}`)
}

export function listarOrcamentos(busca = '', status = 'todos', dataInicio = '', dataFim = '', pagina = 1, tamanho = 20): Promise<Pagina<Orcamento>> {
  const parametros = new URLSearchParams()
  if (busca.trim()) parametros.set('busca', busca.trim())
  parametros.set('status', status)
  if (dataInicio) parametros.set('data_inicio', dataInicio)
  if (dataFim) parametros.set('data_fim', dataFim)
  parametros.set('page', String(pagina))
  parametros.set('size', String(tamanho))
  return apiRequest<Pagina<Orcamento>>(`/orcamentos?${parametros.toString()}`)
}

export async function criarOrcamento(dados: DadosOrcamento): Promise<Orcamento> {
  return apiRequest<Orcamento>('/orcamentos', {
    method: 'POST',
    body: JSON.stringify(normalizarDados(dados, true)),
  })
}

export async function atualizarOrcamento(idOrcamento: number, dados: DadosOrcamento): Promise<Orcamento> {
  return apiRequest<Orcamento>(`/orcamentos/${idOrcamento}`, {
    method: 'PUT',
    body: JSON.stringify(normalizarDados(dados, false)),
  })
}

export function alterarStatusOrcamento(idOrcamento: number, status: OrcamentoStatus): Promise<Orcamento> {
  return apiRequest<Orcamento>(`/orcamentos/${idOrcamento}/status`, {
    method: 'PATCH',
    body: JSON.stringify({ status }),
  })
}

export async function converterOrcamento(id: number, dados: { nome: string; descricao: string | null }): Promise<Project> {
  const nome = dados.nome.trim()
  if (nome.length < 2 || nome.length > 120) throw new Error('Informe um nome entre 2 e 120 caracteres.')
  const descricao = dados.descricao?.trim() || null
  if (descricao && descricao.length > 2000) throw new Error('Descrição deve ter até 2000 caracteres.')
  return apiRequest<Project>(`/orcamentos/${id}/projeto`, { method: 'POST', body: JSON.stringify({ nome, descricao }) })
}

export async function aprovarOrcamento(id: number, dados: { nome: string; descricao: string | null; valor_final: string | number }): Promise<Project> {
  const nome = dados.nome.trim()
  if (nome.length < 2 || nome.length > 120) throw new Error('Informe um nome entre 2 e 120 caracteres.')
  const descricao = dados.descricao?.trim() || null
  if (descricao && descricao.length > 2000) throw new Error('Descrição deve ter até 2000 caracteres.')
  const valorFinal = formatarCentavos(decimalEscalado(String(dados.valor_final), 10, 2))
  if (decimalEscalado(valorFinal, 10, 2) < TOTAL_MINIMO || decimalEscalado(valorFinal, 10, 2) > TOTAL_MAXIMO) throw new Error('Valor final deve ficar entre 0,01 e 9999999999,99.')
  return apiRequest<Project>(`/orcamentos/${id}/aprovar`, { method: 'POST', body: JSON.stringify({ nome, descricao, valor_final: valorFinal }) })
}

export function excluirOrcamento(idOrcamento: number): Promise<void> {
  return apiRequest<void>(`/orcamentos/${idOrcamento}`, { method: 'DELETE' })
}
export function listarOrcamentosCompletos(busca = '', status = 'todos', dataInicio = '', dataFim = ''): Promise<Orcamento[]> {
  return carregarTodasPaginas((pagina) => listarOrcamentos(busca, status, dataInicio, dataFim, pagina, 100))
}
