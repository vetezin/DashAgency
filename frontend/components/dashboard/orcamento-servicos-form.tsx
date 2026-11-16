'use client'

import { useState } from 'react'
import { Plus, Trash2 } from 'lucide-react'

import { Button } from '@/components/dashboard/buttons'
import { Input, Select } from '@/components/dashboard/form-elements'
import { formatCurrency } from '@/lib/masks'
import { type ItemOrcamento, errosItemServico, novoItemServico, subtotalServico } from '@/lib/orcamentos'
import { type Servico } from '@/lib/servicos'

export type LinhaServicoForm = ItemOrcamento & { uid: string }

let contadorLinha = 0
export function novoUidLinha(): string {
  contadorLinha += 1
  return `linha-${contadorLinha}`
}

type Props = {
  linhas: LinhaServicoForm[]
  catalogo: Servico[]
  onChange: (linhas: LinhaServicoForm[]) => void
  desabilitado?: boolean
}

// Linhas históricas mantêm o serviço original; serviço inativo continua visível, mas não é oferecido.
function nomeServicoDaLinha(linha: LinhaServicoForm, catalogo: Servico[]): string {
  const servico = catalogo.find((item) => item.id === linha.servico_id)
  if (servico) return servico.nome
  return `Serviço #${linha.servico_id} (inativo)`
}

export function EditorServicos({ linhas, catalogo, onChange, desabilitado = false }: Props) {
  const [servicoEscolhido, setServicoEscolhido] = useState('')

  function adicionar() {
    const servico = catalogo.find((item) => String(item.id) === servicoEscolhido)
    if (!servico || desabilitado) return
    const jaExiste = linhas.findIndex((l) => l.servico_id === servico.id)
    if (jaExiste >= 0) {
      const novaQuantidade = String(Number(linhas[jaExiste].quantidade) + 1)
      onChange(linhas.map((l, i) => (i === jaExiste ? { ...l, quantidade: novaQuantidade } : l)))
    } else {
      onChange([...linhas, { ...novoItemServico(servico), uid: novoUidLinha() }])
    }
    setServicoEscolhido('')
  }
  function atualizar(indice: number, mudanca: Partial<ItemOrcamento>) {
    onChange(linhas.map((linha, posicao) => (posicao === indice ? { ...linha, ...mudanca } : linha)))
  }
  function remover(indice: number) {
    onChange(linhas.filter((_, posicao) => posicao !== indice))
  }

  return (
    <section aria-label="Serviços do orçamento" className="space-y-4">
      <div className="flex flex-col gap-2 sm:flex-row sm:items-end">
        <div className="flex-1">
          <Select
            id="orcamento-servico-novo"
            label="Serviço do catálogo"
            value={servicoEscolhido}
            disabled={desabilitado || catalogo.length === 0}
            onChange={(event) => setServicoEscolhido(event.target.value)}
            options={[
              { value: '', label: catalogo.length ? 'Selecione um serviço' : 'Nenhum serviço ativo no catálogo' },
              ...catalogo.map((servico) => ({ value: String(servico.id), label: servico.nome })),
            ]}
          />
        </div>
        <Button type="button" variant="outline" disabled={desabilitado || !servicoEscolhido} onClick={adicionar}
          leadingIcon={<Plus className="h-4 w-4" aria-hidden="true" />}>
          Adicionar serviço
        </Button>
      </div>

      {linhas.length === 0 ? (
        <p className="rounded-lg border border-dashed border-border px-4 py-6 text-center text-sm text-muted-foreground">
          Nenhum serviço na composição. O orçamento precisa de pelo menos um serviço.
        </p>
      ) : (
        <div className="overflow-x-auto rounded-xl border border-border">
          <table className="min-w-full divide-y divide-border text-sm">
            <thead className="bg-secondary/30 text-left text-xs font-semibold uppercase tracking-wide text-muted-foreground">
              <tr>
                <th scope="col" className="whitespace-nowrap px-3 py-2">Serviço</th>
                <th scope="col" className="whitespace-nowrap px-3 py-2">Quantidade</th>
                <th scope="col" className="whitespace-nowrap px-3 py-2">Valor unitário</th>
                <th scope="col" className="whitespace-nowrap px-3 py-2">Subtotal</th>
                <th scope="col" className="whitespace-nowrap px-3 py-2">Ações</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-border">
              {linhas.map((linha, indice) => {
                const erros = errosItemServico(linha)
                let subtotal: string | null = null
                try { subtotal = subtotalServico(linha) } catch { subtotal = null }
                return (
                  <tr key={linha.uid}>
                    <td className="whitespace-nowrap px-3 py-2 font-medium text-foreground">{nomeServicoDaLinha(linha, catalogo)}</td>
                    <td className="whitespace-nowrap px-3 py-2">
                      <Input
                        id={`linha-${linha.uid}-quantidade`}
                        inputMode="decimal"
                        disabled={desabilitado}
                        value={linha.quantidade}
                        error={erros.quantidade}
                        onChange={(event) => {
                          let val = event.target.value.replace(',', '.')
                          if (val && !isNaN(Number(val))) val = String(Number(val))
                          atualizar(indice, { quantidade: val })
                        }}
                      />
                    </td>
                    <td className="whitespace-nowrap px-3 py-2 text-foreground">{formatCurrency(linha.valor_unitario)}</td>
                    <td className="whitespace-nowrap px-3 py-2 font-medium text-foreground">{subtotal ? formatCurrency(subtotal) : '—'}</td>
                    <td className="whitespace-nowrap px-3 py-2">
                      <div className="flex gap-1">
                        <Button type="button" variant="ghost" size="sm" disabled={desabilitado}
                          onClick={() => remover(indice)} aria-label={`Remover linha ${indice + 1}`}
                          className="text-destructive hover:bg-destructive/10 hover:text-destructive">
                          <Trash2 className="h-4 w-4" aria-hidden="true" />
                        </Button>
                      </div>
                    </td>
                  </tr>
                )
              })}
            </tbody>
          </table>
        </div>
      )}
    </section>
  )
}