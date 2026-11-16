import { ReactNode } from 'react'

interface Column<T> {
  key: keyof T | string
  label: string
  render?: (item: T) => ReactNode
  className?: string
}

interface DataTableProps<T> {
  columns: Column<T>[]
  data: T[]
  keyExtractor: (item: T) => string | number
  onRowClick?: (item: T) => void
  emptyMessage?: string
  paginacao?: { pagina: number; tamanho: number; totalItens: number; totalPaginas: number; onPageChange: (pagina: number) => void }
}

export function DataTable<T>({ 
  columns, 
  data, 
  keyExtractor, 
  onRowClick,
  paginacao,
  emptyMessage = 'Nenhum dado encontrado'
}: DataTableProps<T>) {
  return (
    <div className="dashboard-data-enter overflow-x-auto rounded-xl border border-border">
      <table className="w-full text-sm">
        <thead>
          <tr className="border-b border-border bg-background">
            {columns.map((column) => (
              <th 
                key={String(column.key)}
                scope="col"
                className={`px-4 py-3 text-left text-xs font-medium text-muted-foreground uppercase tracking-wider ${column.className || ''}`}
              >
                {column.label}
              </th>
            ))}
          </tr>
        </thead>
        <tbody className="divide-y divide-border">
          {data.length === 0 ? (
            <tr>
              <td colSpan={columns.length} className="px-4 py-16 text-center text-sm text-muted-foreground">
                {emptyMessage}
              </td>
            </tr>
          ) : (
            data.map((item) => (
              <tr 
                key={keyExtractor(item)}
                onClick={() => onRowClick?.(item)}
                tabIndex={onRowClick ? 0 : undefined}
                onKeyDown={(event) => {
                  if (onRowClick && event.target === event.currentTarget && (event.key === 'Enter' || event.key === ' ')) {
                    event.preventDefault()
                    onRowClick(item)
                  }
                }}
                className={`hover:bg-secondary/50 transition-colors ${onRowClick ? 'cursor-pointer' : ''}`}
              >
                {columns.map((column) => (
                  <td key={String(column.key)} className={`px-4 py-4 text-sm text-foreground ${column.className || ''}`}>
                    {column.render 
                      ? column.render(item) 
                      : String((item as Record<string, unknown>)[column.key as string] ?? '')
                    }
                  </td>
                ))}
              </tr>
            ))
          )}
        </tbody>
      </table>
      {paginacao && <nav aria-label="Paginação da tabela" className="flex flex-wrap items-center justify-between gap-3 border-t border-border px-4 py-3 text-sm">
        <span>{paginacao.totalItens} registros · Página {paginacao.pagina} de {Math.max(1, paginacao.totalPaginas)}</span>
        <div className="flex gap-2">
          <button type="button" className="rounded-lg border border-border px-3 py-2 disabled:opacity-40" disabled={paginacao.pagina <= 1} onClick={() => paginacao.onPageChange(paginacao.pagina - 1)}>Anterior</button>
          <button type="button" className="rounded-lg border border-border px-3 py-2 disabled:opacity-40" disabled={paginacao.pagina >= paginacao.totalPaginas} onClick={() => paginacao.onPageChange(paginacao.pagina + 1)}>Próxima</button>
        </div>
      </nav>}
    </div>
  )
}

interface StatusBadgeProps {
  status: 'ativo' | 'inativo' | 'pendente' | 'planejado' | 'pausado' | 'concluido' | 'cancelado'
  label: string
}

export function StatusBadge({ status, label }: StatusBadgeProps) {
  const styles = {
    ativo: 'bg-success/10 text-success',
    concluido: 'bg-success/10 text-success',
    inativo: 'bg-muted text-muted-foreground',
    pendente: 'bg-warning/10 text-warning',
    planejado: 'bg-info/10 text-info',
    pausado: 'bg-warning/10 text-warning',
    cancelado: 'bg-destructive/10 text-destructive',
  }

  return (
    <span className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-medium ${styles[status]}`}>
      {label}
    </span>
  )
}
