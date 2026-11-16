'use client'

import { ReactNode } from 'react'
import { Plus, Save } from 'lucide-react'

import { Button } from './buttons'

// Page Header with actions
interface PageHeaderProps {
  title: string
  subtitle?: string
  actions?: ReactNode
  breadcrumb?: {
    label: string
    href?: string
  }[]
}

export function PageHeader({ title, subtitle, actions, breadcrumb }: PageHeaderProps) {
  return (
    <div className="mb-6">
      {breadcrumb && breadcrumb.length > 0 && (
        <nav className="flex items-center gap-2 text-sm mb-3">
          {breadcrumb.map((item, index) => (
            <span key={index} className="flex items-center gap-2">
              {index > 0 && (
                <svg className="w-4 h-4 text-muted-foreground" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M9 5l7 7-7 7" />
                </svg>
              )}
              {item.href ? (
                <a href={item.href} className="text-muted-foreground hover:text-foreground transition-colors">
                  {item.label}
                </a>
              ) : (
                <span className="text-foreground">{item.label}</span>
              )}
            </span>
          ))}
        </nav>
      )}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-foreground">{title}</h1>
          {subtitle && (
            <p className="text-muted-foreground mt-1">{subtitle}</p>
          )}
        </div>
        {actions && (
          <div className="flex items-center gap-3">
            {actions}
          </div>
        )}
      </div>
    </div>
  )
}

// Form Section for grouping form fields
interface FormSectionProps {
  title: string
  descricao?: string
  children: ReactNode
}

export function FormSection({ title, descricao, children }: FormSectionProps) {
  return (
    <div className="bg-card rounded-2xl border border-border p-5 shadow-[0_3px_16px_rgba(15,29,58,0.035)] sm:p-6">
      <div className="mb-6">
        <h3 className="text-lg font-semibold text-card-foreground">{title}</h3>
        {descricao && (
          <p className="text-sm text-muted-foreground mt-1">{descricao}</p>
        )}
      </div>
      <div className="space-y-4">
        {children}
      </div>
    </div>
  )
}

// Form Actions (buttons at bottom of form)
interface FormActionsProps {
  onCancel?: () => void
  onSubmit?: () => void
  cancelLabel?: string
  submitLabel?: string
  isLoading?: boolean
  isDisabled?: boolean
  submitKind?: 'create' | 'save'
}

export function FormActions({
  onCancel,
  onSubmit,
  cancelLabel = 'Cancelar',
  submitLabel = 'Salvar',
  isLoading = false,
  isDisabled = false,
  submitKind = 'save',
}: FormActionsProps) {
  return (
    <div className="flex items-center justify-end gap-3 pt-6 border-t border-border mt-6">
      {onCancel && (
        <Button
          type="button"
          variant="outline"
          onClick={onCancel}
          disabled={isLoading}
        >
          {cancelLabel}
        </Button>
      )}
      <Button
        type="submit"
        onClick={onSubmit}
        disabled={isLoading || isDisabled}
        isLoading={isLoading}
        leadingIcon={
          submitKind === 'create'
            ? <Plus className="h-4 w-4" aria-hidden="true" />
            : <Save className="h-4 w-4" aria-hidden="true" />
        }
      >
        {isLoading ? 'Processando...' : submitLabel}
      </Button>
    </div>
  )
}

// Info Row (for displaying key-value pairs)
interface InfoRowProps {
  label: string
  value: ReactNode
}

export function InfoRow({ label, value }: InfoRowProps) {
  return (
    <div className="flex items-center justify-between py-3 border-b border-border last:border-0">
      <span className="text-sm text-muted-foreground">{label}</span>
      <span className="text-sm font-medium text-foreground">{value}</span>
    </div>
  )
}

// Divider
interface DividerProps {
  label?: string
}

export function Divider({ label }: DividerProps) {
  if (label) {
    return (
      <div className="relative my-6">
        <div className="absolute inset-0 flex items-center">
          <div className="w-full border-t border-border" />
        </div>
        <div className="relative flex justify-center">
          <span className="bg-background px-3 text-sm text-muted-foreground">{label}</span>
        </div>
      </div>
    )
  }
  return <div className="border-t border-border my-6" />
}

// Avatar
interface AvatarProps {
  src?: string
  nome: string
  size?: 'sm' | 'md' | 'lg'
}

export function Avatar({ src, nome, size = 'md' }: AvatarProps) {
  const sizeClasses = {
    sm: 'w-8 h-8 text-xs',
    md: 'w-10 h-10 text-sm',
    lg: 'w-12 h-12 text-base'
  }

  const initials = nome.split(' ').map(n => n[0]).join('').slice(0, 2).toUpperCase()

  if (src) {
    return (
      <img 
        src={src} 
        alt={nome}
        className={`${sizeClasses[size]} rounded-full object-cover`}
      />
    )
  }

  return (
    <div className={`${sizeClasses[size]} rounded-full bg-primary/10 text-primary font-medium flex items-center justify-center`}>
      {initials}
    </div>
  )
}

// Timeline Item
interface TimelineItemProps {
  title: string
  descricao?: string
  timestamp: string
  icon?: ReactNode
  isLast?: boolean
}

export function TimelineItem({ title, descricao, timestamp, icon, isLast = false }: TimelineItemProps) {
  return (
    <div className="flex gap-4">
      <div className="flex flex-col items-center">
        <div className="w-8 h-8 rounded-full bg-secondary flex items-center justify-center flex-shrink-0">
          {icon || (
            <div className="w-2 h-2 rounded-full bg-primary" />
          )}
        </div>
        {!isLast && (
          <div className="w-px flex-1 bg-border mt-2" />
        )}
      </div>
      <div className="flex-1 pb-6">
        <div className="flex items-center justify-between mb-1">
          <h4 className="text-sm font-medium text-foreground">{title}</h4>
          <span className="text-xs text-muted-foreground">{timestamp}</span>
        </div>
        {descricao && (
          <p className="text-sm text-muted-foreground">{descricao}</p>
        )}
      </div>
    </div>
  )
}
