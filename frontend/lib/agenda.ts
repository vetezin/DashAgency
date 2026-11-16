import { apiRequest } from './api'

export const tiposCompromisso = {
  geral: 'Geral', reuniao: 'Reunião', producao: 'Produção', entrega: 'Entrega', atendimento: 'Atendimento', interno: 'Interno',
}
export type TipoCompromisso = keyof typeof tiposCompromisso
export type CompromissoPayload = {
  titulo: string
  data: string
  hora_inicio: string | null
  hora_fim: string | null
  dia_inteiro: boolean
  cliente_id: number | null
  projeto_id: number | null
  tipo: TipoCompromisso
  observacoes: string | null
}
export type Compromisso = CompromissoPayload & {
  id: number
  cliente_nome: string | null
  projeto_nome: string | null
  criado_em: string
  atualizado_em: string
}
const endpoint = '/agenda/compromissos'

export function listarCompromissos(inicio: string, fim: string, signal?: AbortSignal): Promise<Compromisso[]> {
  const params = new URLSearchParams({ data_inicio: inicio, data_fim: fim })
  return apiRequest<Compromisso[]>(`${endpoint}?${params}`, { signal })
}
export function criarCompromisso(payload: CompromissoPayload): Promise<Compromisso> {
  return apiRequest<Compromisso>(endpoint, { method: 'POST', body: JSON.stringify(payload) })
}
export function atualizarCompromisso(id: number, payload: CompromissoPayload): Promise<Compromisso> {
  return apiRequest<Compromisso>(`${endpoint}/${id}`, { method: 'PUT', body: JSON.stringify(payload) })
}
export function excluirCompromisso(id: number): Promise<void> {
  return apiRequest<void>(`${endpoint}/${id}`, { method: 'DELETE' })
}
