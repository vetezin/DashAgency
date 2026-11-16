'use client'

import { ReactNode } from 'react'

interface AlertCardProps {
  variant: 'success' | 'warning' | 'error' | 'info'
  title: string
  descricao?: string
  action?: {
    label: string
    onClick: () => void
  }
  onDismiss?: () => void
}

export function AlertCard({ variant, title, descricao, action, onDismiss }: AlertCardProps) {
  const variantStyles = {
    success: {
      bg: 'bg-success/10 border-success/20',
      icon: 'text-success',
      iconBg: 'bg-success/20'
    },
    warning: {
      bg: 'bg-warning/10 border-warning/20',
      icon: 'text-warning',
      iconBg: 'bg-warning/20'
    },
    error: {
      bg: 'bg-destructive/10 border-destructive/20',
      icon: 'text-destructive',
      iconBg: 'bg-destructive/20'
    },
    info: {
      bg: 'bg-info/10 border-info/20',
      icon: 'text-info',
      iconBg: 'bg-info/20'
    }
  }

  const icons = {
    success: (
      <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
        <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M5 13l4 4L19 7" />
      </svg>
    ),
    warning: (
      <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
        <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 9v2m0 4h.01m-6.938 4h13.856c1.54 0 2.502-1.667 1.732-3L13.732 4c-.77-1.333-2.694-1.333-3.464 0L3.34 16c-.77 1.333.192 3 1.732 3z" />
      </svg>
    ),
    error: (
      <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
        <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 8v4m0 4h.01M21 12a9 9 0 11-18 0 9 9 0 0118 0z" />
      </svg>
    ),
    info: (
      <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
        <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M13 16h-1v-4h-1m1-4h.01M21 12a9 9 0 11-18 0 9 9 0 0118 0z" />
      </svg>
    )
  }

  const styles = variantStyles[variant]

  return (
    <div className={`rounded-lg border p-4 ${styles.bg}`}>
      <div className="flex gap-3">
        <div className={`w-8 h-8 rounded-full ${styles.iconBg} flex items-center justify-center flex-shrink-0`}>
          <span className={styles.icon}>{icons[variant]}</span>
        </div>
        <div className="flex-1 min-w-0">
          <h4 className="text-sm font-semibold text-foreground">{title}</h4>
          {descricao && (
            <p className="text-sm text-muted-foreground mt-1">{descricao}</p>
          )}
          {action && (
            <button
              onClick={action.onClick}
              className="text-sm font-medium text-primary hover:text-primary/80 mt-2 transition-colors"
            >
              {action.label}
            </button>
          )}
        </div>
        {onDismiss && (
          <button
            onClick={onDismiss}
            className="p-1 rounded-lg text-muted-foreground hover:text-foreground hover:bg-secondary/50 transition-colors flex-shrink-0"
          >
            <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M6 18L18 6M6 6l12 12" />
            </svg>
          </button>
        )}
      </div>
    </div>
  )
}

// Alert List (for Dashboard)
interface AlertItem {
  id: string | number
  variant: 'success' | 'warning' | 'error' | 'info'
  title: string
  descricao?: string
  timestamp?: string
}

interface AlertListProps {
  alerts: AlertItem[]
  onDismiss?: (id: string | number) => void
}

export function AlertList({ alerts, onDismiss }: AlertListProps) {
  if (alerts.length === 0) {
    return (
      <div className="text-center py-8 text-muted-foreground text-sm">
        Nenhum alerta no momento
      </div>
    )
  }

  return (
    <div className="space-y-3">
      {alerts.map((alert) => (
        <div key={alert.id} className="relative">
          <AlertCard
            variant={alert.variant}
            title={alert.title}
            descricao={alert.descricao}
            onDismiss={onDismiss ? () => onDismiss(alert.id) : undefined}
          />
          {alert.timestamp && (
            <span className="absolute top-4 right-12 text-xs text-muted-foreground">
              {alert.timestamp}
            </span>
          )}
        </div>
      ))}
    </div>
  )
}
