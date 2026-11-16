'use client'

import { useCallback, useEffect, useRef, useState } from 'react'
import { ApiError } from '@/lib/api'
import { type Pagina, paginaValida } from '@/lib/pagination'

export function useBuscaDigitada(valor: string) {
  const [busca, setBusca] = useState(valor)
  useEffect(() => {
    const timer = window.setTimeout(() => setBusca(valor), 250)
    return () => window.clearTimeout(timer)
  }, [valor])
  return busca
}

export function useListaPaginada<T>(carregar: (pagina: number) => Promise<Pagina<T>>, filtros: string) {
  const [pagina, setPagina] = useState(1)
  const [resultado, setResultado] = useState<Pagina<T>>({ itens: [], page: 1, size: 20, total_itens: 0, total_paginas: 0 })
  const [isLoading, setIsLoading] = useState(true)
  const [feedback, setFeedback] = useState<string | null>(null)
  const [revisao, setRevisao] = useState(0)
  const consulta = useRef(0)
  const anteriores = useRef(filtros)
  const carregarRef = useRef(carregar)
  carregarRef.current = carregar
  useEffect(() => {
    const atual = ++consulta.current
    const mudou = anteriores.current !== filtros
    anteriores.current = filtros
    const solicitada = mudou ? 1 : pagina
    if (mudou && pagina !== 1) { setPagina(1); return }
    let ativo = true
    let corrigindo = false
    setIsLoading(true)
    carregarRef.current(solicitada).then((dados) => {
      if (!ativo || atual !== consulta.current) return
      const correta = paginaValida(solicitada, dados.total_paginas)
      if (correta !== solicitada) { corrigindo = true; setPagina(correta); return }
      setResultado(dados)
      setFeedback(null)
    }).catch((error) => {
      if (ativo && atual === consulta.current) {
        setResultado({ itens: [], page: solicitada, size: 20, total_itens: 0, total_paginas: 0 })
        setFeedback(error instanceof ApiError ? error.message : 'Nao foi possivel carregar a listagem.')
      }
    }).finally(() => { if (ativo && atual === consulta.current && !corrigindo) setIsLoading(false) })
    return () => { ativo = false; consulta.current++ }
  }, [pagina, filtros, revisao])
  const recarregar = useCallback(async () => { setRevisao((valor) => valor + 1) }, [])
  return { resultado, setResultado, pagina, setPagina, isLoading, feedback, setFeedback, recarregar }
}
