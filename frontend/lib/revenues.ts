import { type Pagina, carregarTodasPaginas } from './pagination'
import { apiRequest } from './api'

export type RevenueStatus = 'recebido' | 'pendente' | 'cancelado'

export type Revenue = {
  id: number
  empresa_id: number
  orcamento_id: number | null
  cliente_id: number
  cliente_nome: string
  projeto_id: number
  projeto_nome: string
  categoria_id: number
  categoria_nome: string
  valor: string
  valor_total: string
  data_vencimento: string
  status: RevenueStatus
  descricao: string
  grupo_parcelamento_id: string
  numero_parcela: number
  quantidade_parcelas: number
  criado_em: string | null
  atualizado_em: string | null
}

export type RevenueCreatePayload = {
  orcamento_id?: number
  projeto_id: number
  categoria_id: number
  valor_total: number
  data_vencimento: string
  quantidade_parcelas: number
  status: RevenueStatus
  descricao: string
}

export type RevenueUpdatePayload = {
  projeto_id: number
  categoria_id: number
  valor: number
  data_vencimento: string
  status: RevenueStatus
  descricao: string
}

export const revenueStatusOptions: Array<{ value: RevenueStatus; label: string }> = [
  { value: 'pendente', label: 'Pendente' },
  { value: 'recebido', label: 'Recebida' },
  { value: 'cancelado', label: 'Cancelada' },
]

export function listRevenues(search = '', status = 'todos', projectId = '', categoryId = '', pagina = 1, tamanho = 20): Promise<Pagina<Revenue>> {
  const params = new URLSearchParams()
  if (search.trim()) params.set('busca', search.trim())
  if (projectId) params.set('projeto_id', projectId)
  if (categoryId) params.set('categoria_id', categoryId)
  params.set('status', status)
  params.set('page', String(pagina))
  params.set('size', String(tamanho))
  return apiRequest<Pagina<Revenue>>(`/receitas?${params.toString()}`)
}

export function getRevenue(revenueId: number): Promise<Revenue> {
  return apiRequest<Revenue>(`/receitas/${revenueId}`)
}

export function createRevenue(payload: RevenueCreatePayload): Promise<Revenue[]> {
  return apiRequest<Revenue[]>('/receitas', {
    method: 'POST',
    body: JSON.stringify(payload),
  })
}

export function updateRevenue(revenueId: number, payload: RevenueUpdatePayload): Promise<Revenue> {
  return apiRequest<Revenue>(`/receitas/${revenueId}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  })
}

export function updateRevenueStatus(revenueId: number, status: RevenueStatus): Promise<Revenue> {
  return apiRequest<Revenue>(`/receitas/${revenueId}/status`, {
    method: 'PATCH',
    body: JSON.stringify({ status }),
  })
}

export function deleteRevenueGroup(groupId: string): Promise<void> {
  return apiRequest<void>(`/receitas/grupos/${groupId}`, { method: 'DELETE' })
}

export function listRevenuesCompletos(search = '', status = 'todos', projectId = '', categoryId = ''): Promise<Revenue[]> {
  return carregarTodasPaginas((pagina) => listRevenues(search, status, projectId, categoryId, pagina, 100))
}
