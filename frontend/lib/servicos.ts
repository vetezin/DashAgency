import { apiRequest } from './api'
import { type Pagina, carregarTodasPaginas } from './pagination'

export type Servico = {
  id: number
  empresa_id: number
  nome: string
  descricao: string | null
  preco_base: string
  ativo: boolean
  criado_em: string | null
  atualizado_em: string | null
}

export type DadosServico = {
  nome: string
  descricao: string | null
  preco_base: string
  ativo: boolean
}

function normalizarDados(dados: DadosServico): DadosServico {
  const nome = dados.nome.trim()
  if (nome.length < 2 || nome.length > 150) throw new Error('Informe um nome entre 2 e 150 caracteres.')
  const preco = dados.preco_base.trim().replace(',', '.')
  if (!/^\d{1,10}(\.\d{1,2})?$/.test(preco)) {
    throw new Error('Informe um preço entre 0 e 9999999999,99, com até 2 casas decimais.')
  }
  if (typeof dados.ativo !== 'boolean') throw new Error('Informe a atividade do serviço.')
  const [inteiro, decimal = ''] = preco.split('.')
  return { nome, descricao: dados.descricao?.trim() || null, preco_base: `${Number(inteiro)}.${decimal.padEnd(2, '0')}`, ativo: dados.ativo }
}

export function listarServicos(busca = '', status = 'todos', pagina = 1, tamanho = 20): Promise<Pagina<Servico>> {
  const parametros = new URLSearchParams()
  if (busca.trim()) parametros.set('busca', busca.trim())
  parametros.set('status', status)
  parametros.set('page', String(pagina))
  parametros.set('size', String(tamanho))
  return apiRequest<Pagina<Servico>>(`/servicos?${parametros.toString()}`)
}

export function listarServicosCompletos(busca = '', status = 'todos'): Promise<Servico[]> {
  return carregarTodasPaginas(pagina => listarServicos(busca, status, pagina, 100))
}

export function buscarServico(id: number): Promise<Servico> {
  return apiRequest<Servico>(`/servicos/${id}`)
}

export async function criarServico(dados: DadosServico): Promise<Servico> {
  return apiRequest<Servico>('/servicos', { method: 'POST', body: JSON.stringify(normalizarDados(dados)) })
}

export async function atualizarServico(id: number, dados: DadosServico): Promise<Servico> {
  return apiRequest<Servico>(`/servicos/${id}`, { method: 'PUT', body: JSON.stringify(normalizarDados(dados)) })
}

export async function alterarStatusServico(id: number, ativo: boolean): Promise<Servico> {
  if (typeof ativo !== 'boolean') throw new Error('Informe a atividade do serviço.')
  return apiRequest<Servico>(`/servicos/${id}/status`, { method: 'PATCH', body: JSON.stringify({ ativo }) })
}
