import { type Pagina, carregarTodasPaginas } from './pagination'
import { apiRequest } from './api'

export type Client = {
  id: number
  empresa_id: number
  nome: string
  nome_empresa: string
  documento: string
  email: string
  telefone: string
  endereco: string | null
  observacoes: string | null
  ativo: boolean
  criado_em: string | null
  atualizado_em: string | null
}

export type ClientPayload = {
  nome: string
  nome_empresa: string
  documento: string
  email: string
  telefone: string
  endereco: string | null
  observacoes: string | null
  ativo: boolean
}

export function listClients(search = '', status = 'todos', pagina = 1, tamanho = 20): Promise<Pagina<Client>> {
  const params = new URLSearchParams()
  if (search.trim()) params.set('busca', search.trim())
  params.set('status', status)
  params.set('page', String(pagina))
  params.set('size', String(tamanho))
  return apiRequest<Pagina<Client>>(`/clientes?${params.toString()}`)
}

export function getClient(clientId: number): Promise<Client> {
  return apiRequest<Client>(`/clientes/${clientId}`)
}

export function createClient(payload: ClientPayload): Promise<Client> {
  return apiRequest<Client>('/clientes', {
    method: 'POST',
    body: JSON.stringify(payload),
  })
}

export function updateClient(clientId: number, payload: ClientPayload): Promise<Client> {
  return apiRequest<Client>(`/clientes/${clientId}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  })
}

export function updateClientStatus(clientId: number, isActive: boolean): Promise<Client> {
  return apiRequest<Client>(`/clientes/${clientId}/status`, {
    method: 'PATCH',
    body: JSON.stringify({ ativo: isActive }),
  })
}

export function deleteClient(clientId: number): Promise<void> {
  return apiRequest<void>(`/clientes/${clientId}`, { method: 'DELETE' })
}

export function listClientsCompletos(search = '', status = 'todos'): Promise<Client[]> {
  return carregarTodasPaginas((pagina) => listClients(search, status, pagina, 100))
}
