import { ReactNode } from 'react'
import { Plus } from 'lucide-react'

import { Button } from './buttons'
import { Skeleton } from '@/components/ui/skeleton'

interface StatCardProps {
  title: string
  value: string
  isLoading?: boolean
  change?: {
    value: string
    type: 'positive' | 'negative' | 'neutral'
  }
  icon?: ReactNode
}

export function StatCard({ title, value, change, icon, isLoading = false }: StatCardProps) {
  return (
    <div className="bg-card rounded-2xl border border-border shadow-[0_3px_16px_rgba(15,29,58,0.035)] p-5 hover:border-primary/30 transition-colors">
      <div className="flex items-start justify-between">
        <div className="space-y-2">
          <p className="text-sm text-muted-foreground">{title}</p>
          {isLoading ? (
            <div role="status" aria-label={`Carregando ${title}`} aria-busy="true"><Skeleton className="h-9 w-36" /></div>
          ) : <p className="dashboard-data-enter text-3xl font-semibold tabular-nums tracking-tight text-card-foreground">{value}</p>}
          {change && (
            <p className={`text-sm font-medium ${
              change.type === 'positive' ? 'text-success' :
              change.type === 'negative' ? 'text-destructive' :
              'text-muted-foreground'
            }`}>
              {change.type === 'positive' && '+'}
              {change.value}
            </p>
          )}
        </div>
        {icon && (
          <div className="p-2.5 rounded-lg bg-secondary">
            {icon}
          </div>
        )}
      </div>
    </div>
  )
}

interface ContentCardProps {
  title: string
  subtitle?: string
  children: ReactNode
  action?: {
    label: string
    onClick?: () => void
  }
}

export function ContentCard({ title, subtitle, children, action }: ContentCardProps) {
  return (
    <div className="bg-card rounded-2xl border border-border shadow-[0_3px_16px_rgba(15,29,58,0.035)]">
      <div className="flex flex-col gap-3 border-b border-border px-5 py-4 sm:flex-row sm:items-center sm:justify-between">
        <div className="min-w-0">
          <h3 className="font-semibold text-card-foreground">{title}</h3>
          {subtitle && (
            <p className="text-sm text-muted-foreground">{subtitle}</p>
          )}
        </div>
        {action && (
          <Button
            type="button"
            size="sm"
            leadingIcon={<Plus className="h-4 w-4" aria-hidden="true" />}
            onClick={action.onClick}
            className="self-start sm:self-auto"
          >
            {action.label}
          </Button>
        )}
      </div>
      <div className="p-5">
        {children}
      </div>
    </div>
  )
}
