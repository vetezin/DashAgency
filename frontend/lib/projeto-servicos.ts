import { apiRequest } from './api'

export type ProjetoServico = {
  id: number
  servico_id: number
  descricao: string
  quantidade: string
  valor_unitario: string
  subtotal: string
  coluna_id: number
  ordem_na_coluna: number | null
}
export type ColunaKanban = { id: number; nome: string; ordem: number; essencial: boolean }

function quantidadeValida(valor: string): string {
  const normalizada = valor.trim().replace(',', '.')
  if (!/^\d{1,9}(\.\d{1,3})?$/.test(normalizada) || Number(normalizada) <= 0)
    throw new Error('Informe uma quantidade positiva com até 3 casas decimais.')
  return normalizada
}
export function listarServicosProjeto(id: number): Promise<ProjetoServico[]> {
  return apiRequest(`/projetos/${id}/servicos`)
}
export async function adicionarServicoProjeto(id: number, servicoId: number, quantidade: string): Promise<void> {
  return apiRequest(`/projetos/${id}/servicos`, {method:'POST',body:JSON.stringify({servico_id:servicoId,quantidade:quantidadeValida(quantidade)})})
}
export async function atualizarQuantidadeProjeto(id: number, itemId: number, quantidade: string): Promise<void> {
  return apiRequest(`/projetos/${id}/servicos/${itemId}`, {method:'PATCH',body:JSON.stringify({quantidade:quantidadeValida(quantidade)})})
}
export function removerServicoProjeto(id: number, itemId: number): Promise<void> {
  return apiRequest(`/projetos/${id}/servicos/${itemId}`, {method:'DELETE'})
}
export function moverServicoProjeto(id: number, itemId: number, colunaId: number): Promise<void> {
  return apiRequest(`/projetos/${id}/servicos/${itemId}/coluna`, {method:'PATCH',body:JSON.stringify({coluna_id:colunaId})})
}
export function listarColunasKanban(): Promise<ColunaKanban[]> {
  return apiRequest('/projetos/colunas-kanban')
}
export async function salvarColunaKanban(nome: string, id?: number): Promise<ColunaKanban> {
  const normalizado = nome.trim()
  if (!normalizado || normalizado.length > 50) throw new Error('Nome da coluna deve ter entre 1 e 50 caracteres.')
  return apiRequest(`/projetos/colunas-kanban${id ? `/${id}` : ''}`, {method:id ? 'PATCH' : 'POST',body:JSON.stringify({nome:normalizado})})
}
export function excluirColunaKanban(id: number): Promise<void> {
  return apiRequest(`/projetos/colunas-kanban/${id}`, {method:'DELETE'})
}
export function ordenarColunasKanban(ids: number[]): Promise<void> {
  return apiRequest('/projetos/colunas-kanban/ordem', {method:'PUT',body:JSON.stringify({ids})})
}
