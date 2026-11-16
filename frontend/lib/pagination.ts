export type Pagina<T> = {
  itens: T[]
  page: number
  size: number
  total_itens: number
  total_paginas: number
  totais?: { total: string; recebido?: string; pago?: string; pendente?: string; cancelado?: string }
}

export async function carregarTodasPaginas<T>(carregar: (pagina: number) => Promise<Pagina<T>>): Promise<T[]> {
  const primeira = await carregar(1)
  const itens = [...primeira.itens]
  for (let pagina = 2; pagina <= primeira.total_paginas; pagina++) {
    itens.push(...(await carregar(pagina)).itens)
  }
  return itens
}

export function paginaValida(pagina: number, totalPaginas: number): number {
  return Math.max(1, Math.min(pagina, totalPaginas || 1))
}
