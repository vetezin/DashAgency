import { type Pagina, carregarTodasPaginas } from './pagination'
import { apiRequest } from './api'

export type ExpenseStatus = 'pago' | 'pendente' | 'cancelado'

export type Expense = {
  id: number
  empresa_id: number
  projeto_id: number
  projeto_nome: string
  categoria_id: number
  categoria_nome: string
  valor: string
  valor_total: string
  data_vencimento: string
  status: ExpenseStatus
  descricao: string
  grupo_parcelamento_id: string
  numero_parcela: number
  quantidade_parcelas: number
  criado_em: string | null
  atualizado_em: string | null
}

export type ExpenseCreatePayload = {
  projeto_id: number
  categoria_id: number
  valor_total: number
  data_vencimento: string
  quantidade_parcelas: number
  status: ExpenseStatus
  descricao: string
}

export type ExpenseUpdatePayload = {
  projeto_id: number
  categoria_id: number
  valor: number
  data_vencimento: string
  status: ExpenseStatus
  descricao: string
}

export const expenseStatusOptions: Array<{ value: ExpenseStatus; label: string }> = [
  { value: 'pendente', label: 'Pendente' },
  { value: 'pago', label: 'Paga' },
  { value: 'cancelado', label: 'Cancelada' },
]

export function listExpenses(search = '', status = 'todos', projectId = '', categoryId = '', pagina = 1, tamanho = 20): Promise<Pagina<Expense>> {
  const params = new URLSearchParams()
  if (search.trim()) params.set('busca', search.trim())
  if (projectId) params.set('projeto_id', projectId)
  if (categoryId) params.set('categoria_id', categoryId)
  params.set('status', status)
  params.set('page', String(pagina))
  params.set('size', String(tamanho))
  return apiRequest<Pagina<Expense>>(`/despesas?${params.toString()}`)
}

export function getExpense(expenseId: number): Promise<Expense> {
  return apiRequest<Expense>(`/despesas/${expenseId}`)
}

export function createExpense(payload: ExpenseCreatePayload): Promise<Expense[]> {
  return apiRequest<Expense[]>('/despesas', {
    method: 'POST',
    body: JSON.stringify(payload),
  })
}

export function updateExpense(expenseId: number, payload: ExpenseUpdatePayload): Promise<Expense> {
  return apiRequest<Expense>(`/despesas/${expenseId}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  })
}

export function updateExpenseStatus(expenseId: number, status: ExpenseStatus): Promise<Expense> {
  return apiRequest<Expense>(`/despesas/${expenseId}/status`, {
    method: 'PATCH',
    body: JSON.stringify({ status }),
  })
}

export function deleteExpenseGroup(groupId: string): Promise<void> {
  return apiRequest<void>(`/despesas/grupos/${groupId}`, { method: 'DELETE' })
}

export function listExpensesCompletos(search = '', status = 'todos', projectId = '', categoryId = ''): Promise<Expense[]> {
  return carregarTodasPaginas((pagina) => listExpenses(search, status, projectId, categoryId, pagina, 100))
}
