import { type Pagina, carregarTodasPaginas } from './pagination'
import { apiRequest } from './api'

export type TipoCategoria = 'receita' | 'despesa'

export type Categoria = {
  id: number
  empresa_id: number
  nome: string
  tipo: TipoCategoria
  ativo: boolean
  quantidade_lancamentos: number
  valor_total: string
  criado_em: string | null
  atualizado_em: string | null
}

export type DadosCategoria = {
  nome: string
  tipo: TipoCategoria
  ativo: boolean
}

export function listarCategorias(busca = '', tipo = 'todos', status = 'todos', pagina = 1, tamanho = 20): Promise<Pagina<Categoria>> {
  const parametros = new URLSearchParams()
  if (busca.trim()) parametros.set('busca', busca.trim())
  parametros.set('tipo', tipo)
  parametros.set('status', status)
  parametros.set('page', String(pagina))
  parametros.set('size', String(tamanho))
  return apiRequest<Pagina<Categoria>>(`/categorias?${parametros.toString()}`)
}

export function criarCategoria(dados: DadosCategoria): Promise<Categoria> {
  return apiRequest<Categoria>('/categorias', {
    method: 'POST',
    body: JSON.stringify(dados),
  })
}

export function atualizarCategoria(idCategoria: number, dados: DadosCategoria): Promise<Categoria> {
  return apiRequest<Categoria>(`/categorias/${idCategoria}`, {
    method: 'PUT',
    body: JSON.stringify(dados),
  })
}

export function atualizarStatusCategoria(idCategoria: number, ativo: boolean): Promise<Categoria> {
  return apiRequest<Categoria>(`/categorias/${idCategoria}/status`, {
    method: 'PATCH',
    body: JSON.stringify({ ativo: ativo }),
  })
}

export function excluirCategoria(idCategoria: number): Promise<void> {
  return apiRequest<void>(`/categorias/${idCategoria}`, { method: 'DELETE' })
}

export function listarCategoriasCompletos(busca = '', tipo = 'todos', status = 'todos'): Promise<Categoria[]> {
  return carregarTodasPaginas((pagina) => listarCategorias(busca, tipo, status, pagina, 100))
}
