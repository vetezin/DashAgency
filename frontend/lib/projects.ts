import { type Pagina, carregarTodasPaginas } from './pagination'
import { apiRequest } from './api'

export type ProjectStatus = 'planejado' | 'ativo' | 'pausado' | 'concluido' | 'cancelado'

export type Project = {
  id: number
  empresa_id: number
  cliente_id: number
  cliente_nome: string
  cliente_nome_empresa: string
  nome: string
  receita_prevista: string
  custo_previsto: string
  status: ProjectStatus
  descricao: string | null
  criado_em: string | null
  atualizado_em: string | null
  orcamento_id?: number | null
  motivo_cancelamento?: string | null
}

export type ProjectPayload = {
  motivo_cancelamento?: string | null
  cliente_id: number
  nome: string
  receita_prevista: number
  custo_previsto: number
  status: ProjectStatus
  descricao: string | null
}

export const projectStatusOptions: Array<{ value: ProjectStatus; label: string }> = [
  { value: 'planejado', label: 'Planejado' },
  { value: 'ativo', label: 'Em andamento' },
  { value: 'pausado', label: 'Pausado' },
  { value: 'concluido', label: 'Concluido' },
  { value: 'cancelado', label: 'Cancelado' },
]

export function projectStatusLabel(status: ProjectStatus): string {
  return projectStatusOptions.find((option) => option.value === status)?.label ?? status
}

export function listProjects(search = '', status = 'todos', pagina = 1, tamanho = 20): Promise<Pagina<Project>> {
  const params = new URLSearchParams()
  if (search.trim()) params.set('busca', search.trim())
  params.set('status', status)
  params.set('page', String(pagina))
  params.set('size', String(tamanho))
  return apiRequest<Pagina<Project>>(`/projetos?${params.toString()}`)
}

export function getProject(projectId: number): Promise<Project> {
  return apiRequest<Project>(`/projetos/${projectId}`)
}

export function createProject(payload: ProjectPayload): Promise<Project> {
  return apiRequest<Project>('/projetos', {
    method: 'POST',
    body: JSON.stringify(payload),
  })
}

export function updateProject(projectId: number, payload: ProjectPayload): Promise<Project> {
  return apiRequest<Project>(`/projetos/${projectId}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  })
}

export async function updateProjectStatus(projectId: number, status: ProjectStatus, motivo?: string): Promise<Project> {
  const motivo_cancelamento = motivo?.trim()
  if (status === 'cancelado' && (!motivo_cancelamento || motivo_cancelamento.length < 50)) throw new Error('Informe um motivo com pelo menos 50 caracteres.')
  return apiRequest<Project>(`/projetos/${projectId}/status`, {
    method: 'PATCH',
    body: JSON.stringify({ status, ...(status === 'cancelado' ? { motivo_cancelamento } : {}) }),
  })
}

export function deleteProject(projectId: number): Promise<void> {
  return apiRequest<void>(`/projetos/${projectId}`, { method: 'DELETE' })
}

export function listProjectsCompletos(search = '', status = 'todos'): Promise<Project[]> {
  return carregarTodasPaginas((pagina) => listProjects(search, status, pagina, 100))
}
