import { apiRequest } from '@/lib/api'

export type PontoDiario = { data: string; receitas: string; despesas: string }
export type ResumoPainel = {
  mes: string
  inicio: string
  fim: string
  total_receitas: string
  total_despesas: string
  lucro_total: string
  margem_lucro: string | null
  serie_diaria: PontoDiario[]
}

export function obterResumoPainel(signal?: AbortSignal): Promise<ResumoPainel> {
  return apiRequest<ResumoPainel>('/painel/resumo', { signal })
}

// Dinheiro exibido nunca passa por Number, inclusive totais acima de MAX_SAFE_INTEGER.
export function formatarDecimal(valor: string): string {
  if (!/^-?\d+(\.\d{1,2})?$/.test(valor)) throw new Error('Valor decimal inválido')
  const [inteiro, fracao = ''] = valor.split('.')
  return `${inteiro.replace(/\B(?=(\d{3})+(?!\d))/g, '.')},${fracao.padEnd(2, '0')}`
}

export function prepararSerie(pontos: PontoDiario[]) {
  return pontos.map((ponto) => ({
    ...ponto,
    // Coordenadas aproximadas são somente visuais; tooltip e tabela usam strings originais.
    receitasCoordenada: Number(ponto.receitas),
    despesasCoordenada: Number(ponto.despesas),
  }))
}

export function formatarData(data: string): string {
  return data.split('-').reverse().join('/')
}
