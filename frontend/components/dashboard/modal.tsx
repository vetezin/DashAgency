'use client'

import { ReactNode, useEffect, useRef, useId } from 'react'
import { Trash2 } from 'lucide-react'

import { Button } from './buttons'

interface ModalProps {
  isOpen: boolean
  onClose: () => void
  title?: string
  descricao?: string
  children: ReactNode
  size?: 'sm' | 'md' | 'lg' | 'xl' | '2xl' | '4xl'
  showCloseButton?: boolean
}

export function Modal({ 
  isOpen, 
  onClose, 
  title, 
  descricao, 
  children, 
  size = 'md',
  showCloseButton = true
}: ModalProps) {
  const dialogRef = useRef<HTMLDivElement | null>(null)
  const fecharRef = useRef(onClose)
  fecharRef.current = onClose
  const id = useId()

  useEffect(() => {
    if (!isOpen) return
    const anterior = document.activeElement as HTMLElement | null
    const overflow = document.body.style.overflow
    const focaveis = () => Array.from(dialogRef.current?.querySelectorAll<HTMLElement>(
      'button:not(:disabled), input:not(:disabled), select:not(:disabled), textarea:not(:disabled), a[href], [tabindex]:not([tabindex="-1"])',
    ) ?? []).filter(element => !element.hidden && element.getAttribute('aria-hidden') !== 'true')
    const handleKey = (event: KeyboardEvent) => {
      if (event.key === 'Escape') fecharRef.current()
      if (event.key !== 'Tab') return
      const elementos = focaveis()
      const primeiro = elementos[0]
      const ultimo = elementos[elementos.length - 1]
      if (!primeiro) { event.preventDefault(); dialogRef.current?.focus(); return }
      if (event.shiftKey && (document.activeElement === primeiro || !elementos.includes(document.activeElement as HTMLElement))) {
        event.preventDefault(); ultimo.focus()
      } else if (!event.shiftKey && (document.activeElement === ultimo || !elementos.includes(document.activeElement as HTMLElement))) {
        event.preventDefault(); primeiro.focus()
      }
    }
    const conterFoco = (event: FocusEvent) => {
      if (!dialogRef.current?.contains(event.target as Node)) dialogRef.current?.focus()
    }
    dialogRef.current?.focus()
    document.addEventListener('keydown', handleKey)
    document.addEventListener('focusin', conterFoco)
    document.body.style.overflow = 'hidden'
    return () => {
      document.removeEventListener('keydown', handleKey)
      document.removeEventListener('focusin', conterFoco)
      document.body.style.overflow = overflow
      if (anterior?.isConnected !== false) anterior?.focus()
    }
  }, [isOpen])

  if (!isOpen) return null
 
  const sizeClasses = {
    sm: 'max-w-sm',
    md: 'max-w-md',
    lg: 'max-w-lg',
    xl: 'max-w-xl',
    '2xl': 'max-w-2xl',
    '4xl': 'max-w-4xl'
  }

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4">
      {/* Overlay */}
      <div 
        className="absolute inset-0 bg-black/60"
        onClick={onClose}
      />
      
      {/* Modal Content */}
      <div ref={dialogRef} role="dialog" aria-modal={true}
        aria-labelledby={title ? `${id}-titulo` : undefined}
        aria-label={title ? undefined : 'Confirmação'}
        aria-describedby={descricao ? `${id}-descricao` : undefined}
        tabIndex={-1} className={`
        relative flex max-h-[calc(100dvh-2rem)] w-full flex-col ${sizeClasses[size]} bg-card rounded-xl border border-border
        shadow-2xl animate-in fade-in zoom-in-[98%] duration-200 motion-reduce:animate-none
      `}>
        {/* Header */}
        {(title || showCloseButton) && (
          <div className="flex shrink-0 items-start justify-between px-6 py-4 border-b border-border">
            <div>
              {title && <h2 id={`${id}-titulo`} className="text-lg font-semibold text-card-foreground">{title}</h2>}
              {descricao && <p id={`${id}-descricao`} className="text-sm text-muted-foreground mt-1">{descricao}</p>}
            </div>
            {showCloseButton && (
              <button
                type="button"
                aria-label="Fechar modal"
                onClick={onClose}
                className="p-1 rounded-lg text-muted-foreground hover:text-foreground hover:bg-secondary transition-colors"
              >
                <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M6 18L18 6M6 6l12 12" />
                </svg>
              </button>
            )}
          </div>
        )}
        
        {/* Body */}
        <div className="min-h-0 overflow-y-auto px-6 py-4">
          {children}
        </div>
      </div>
    </div>
  )
}

// Confirmation Modal
interface ConfirmModalProps {
  isOpen: boolean
  onClose: () => void
  onConfirm: () => void
  title: string
  message: string
  confirmLabel?: string
  cancelLabel?: string
  variant?: 'danger' | 'warning' | 'default'
  isLoading?: boolean
}

export function ConfirmModal({
  isOpen,
  onClose,
  onConfirm,
  title,
  message,
  confirmLabel = 'Confirmar',
  cancelLabel = 'Cancelar',
  variant = 'default',
  isLoading = false
}: ConfirmModalProps) {
  const iconStyles = {
    danger: 'bg-destructive/10 text-destructive',
    warning: 'bg-warning/10 text-warning',
    default: 'bg-primary/10 text-primary'
  }

  return (
    <Modal isOpen={isOpen} onClose={onClose} size="sm" showCloseButton={false}>
      <div className="text-center">
        <div className={`w-12 h-12 rounded-full ${iconStyles[variant]} flex items-center justify-center mx-auto mb-4`}>
          {variant === 'danger' ? (
            <svg className="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M19 7l-.867 12.142A2 2 0 0116.138 21H7.862a2 2 0 01-1.995-1.858L5 7m5 4v6m4-6v6m1-10V4a1 1 0 00-1-1h-4a1 1 0 00-1 1v3M4 7h16" />
            </svg>
          ) : variant === 'warning' ? (
            <svg className="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 9v2m0 4h.01m-6.938 4h13.856c1.54 0 2.502-1.667 1.732-3L13.732 4c-.77-1.333-2.694-1.333-3.464 0L3.34 16c-.77 1.333.192 3 1.732 3z" />
            </svg>
          ) : (
            <svg className="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M8.228 9c.549-1.165 2.03-2 3.772-2 2.21 0 4 1.343 4 3 0 1.4-1.278 2.575-3.006 2.907-.542.104-.994.54-.994 1.093m0 3h.01M21 12a9 9 0 11-18 0 9 9 0 0118 0z" />
            </svg>
          )}
        </div>
        <h3 className="text-lg font-semibold text-foreground mb-2">{title}</h3>
        <p className="text-sm text-muted-foreground mb-6">{message}</p>
        <div className="flex gap-3">
          <Button
            type="button"
            variant="outline"
            onClick={onClose}
            disabled={isLoading}
            className="flex-1"
          >
            {cancelLabel}
          </Button>
          <Button
            type="button"
            variant={variant === 'danger' ? 'destructive' : 'primary'}
            onClick={onConfirm}
            isLoading={isLoading}
            leadingIcon={variant === 'danger' ? <Trash2 className="h-4 w-4" aria-hidden="true" /> : undefined}
            className="flex-1"
          >
            {isLoading ? 'Processando...' : confirmLabel}
          </Button>
        </div>
      </div>
    </Modal>
  )
}
