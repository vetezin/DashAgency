'use client'

import React, { useState, useEffect } from 'react'
import { Button } from './buttons'
import { Input, Select } from './form-elements'
import { ProjetoServico, ColunaKanban } from '@/lib/projeto-servicos'

interface Props {
  itens: ProjetoServico[]
  colunas: ColunaKanban[]
  busy: boolean
  onQuantidade: (itemId: number, quantidade: string) => Promise<void> | void
  onRemover: (itemId: number) => Promise<void> | void
  onMover: (itemId: number, colunaId: number) => Promise<void> | void
}

function ItemLinha({ item, colunas, unico, busy, onQuantidade, onRemover, onMover }: { item: ProjetoServico; colunas: ColunaKanban[]; unico: boolean; busy: boolean; onQuantidade: Props['onQuantidade']; onRemover: Props['onRemover']; onMover: Props['onMover'] }) {
  const [qtd, setQtd] = useState(item.quantidade)
  useEffect(() => { setQtd(item.quantidade) }, [item.quantidade])
  return (
    <tr className="border-b border-border/50 text-sm hover:bg-secondary/20">
      <td className="p-3 font-medium text-foreground">{item.descricao}</td>
      <td className="p-3 text-right">R$ {Number(item.valor_unitario).toLocaleString('pt-BR', { minimumFractionDigits: 2 })}</td>
      <td className="p-3">
        <Select aria-label={`Coluna de ${item.descricao}`} disabled={busy} value={String(item.coluna_id)} onChange={e => onMover(item.id, Number(e.target.value))} options={colunas.map(c => ({ value: String(c.id), label: c.nome }))} />
      </td>
      <td className="p-3 text-right">
        <Button size="sm" variant="destructiveSoft" disabled={busy || unico} onClick={() => onRemover(item.id)}>Remover</Button>
      </td>
    </tr>
  )
}

export function ProjetoServicosLista({ itens, colunas, busy, onQuantidade, onRemover, onMover }: Props) {
  return (
    <div className="overflow-x-auto rounded-xl border border-border bg-card">
      <table className="w-full text-left">
        <thead className="bg-secondary/40 text-xs font-semibold uppercase text-muted-foreground border-b border-border">
          <tr>
            <th className="p-3">Descrição</th>
            <th className="p-3 text-right">Valor Unit.</th>
            <th className="p-3">Status / Coluna</th>
            <th className="p-3 text-right">Ações</th>
          </tr>
        </thead>
        <tbody>
          {itens.length === 0 ? (
            <tr>
              <td colSpan={4} className="p-6 text-center text-sm text-muted-foreground italic">
                Nenhum serviço cadastrado neste projeto.
              </td>
            </tr>
          ) : (
            itens.map(item => (
              <ItemLinha key={item.id} item={item} colunas={colunas} unico={itens.length <= 1} busy={busy} onQuantidade={onQuantidade} onRemover={onRemover} onMover={onMover} />
            ))
          )}
        </tbody>
      </table>
    </div>
  )
}
