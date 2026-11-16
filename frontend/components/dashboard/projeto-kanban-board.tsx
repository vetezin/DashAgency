'use client'

import React from 'react'
import { ProjetoServico, ColunaKanban } from '@/lib/projeto-servicos'

interface Props {
  itens: ProjetoServico[]
  colunas: ColunaKanban[]
  busy: boolean
  onMover: (itemId: number, colunaId: number) => Promise<void> | void
}

function formatarQuantidade(valor: string): string {
  const num = Number(valor)
  if (!Number.isFinite(num)) return valor
  return num.toLocaleString('pt-BR', { maximumFractionDigits: 3 })
}

export function ProjetoKanbanBoard({ itens, colunas, busy, onMover }: Props) {
  const colunasOrdenadas = [...colunas].sort((a, b) => a.ordem - b.ordem)

  return (
    <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
      {colunasOrdenadas.map(coluna => {
        const servicosColuna = itens.filter(i => i.coluna_id === coluna.id)
        return (
          <section
            key={coluna.id}
            onDragOver={e => e.preventDefault()}
            onDrop={e => {
              e.preventDefault()
              if (busy) return
              const idStr = e.dataTransfer.getData('text/plain')
              const itemId = Number(idStr)
              const targetItem = itens.find(i => i.id === itemId)
              if (targetItem && targetItem.coluna_id !== coluna.id) {
                onMover(itemId, coluna.id)
              }
            }}
            className="rounded-xl border border-border bg-card/60 p-3 flex flex-col gap-3 min-h-[220px]"
          >
            <div className="flex items-center justify-between pb-2 border-b border-border">
              <h3 className="font-semibold text-sm text-foreground flex items-center gap-2">
                <span>{coluna.nome}</span>
                <span className="text-xs px-2 py-0.5 rounded-full bg-secondary text-muted-foreground font-mono">
                  {servicosColuna.length}
                </span>
              </h3>
            </div>

            <div className="flex flex-col gap-2.5 flex-1">
              {servicosColuna.length === 0 ? (
                <p className="text-xs text-muted-foreground text-center my-auto italic">Nenhum serviço nesta coluna</p>
              ) : (
                servicosColuna.map(item => (
                  <article
                    key={item.id}
                    draggable={!busy}
                    onDragStart={e => e.dataTransfer.setData('text/plain', String(item.id))}
                    className="p-3 rounded-lg border border-border bg-card shadow-sm flex flex-col gap-2 hover:border-primary/40 transition-colors cursor-grab active:cursor-grabbing"
                  >
                    <div className="flex justify-between items-start gap-2">
                      <p className="font-medium text-sm text-foreground leading-tight">{item.descricao}</p>
                      <span className="text-xs font-semibold text-primary whitespace-nowrap">
                        R$ {Number(item.subtotal).toLocaleString('pt-BR', { minimumFractionDigits: 2 })}
                      </span>
                    </div>
                  </article>
                ))
              )}
            </div>
          </section>
        )
      })}
    </div>
  )
}
