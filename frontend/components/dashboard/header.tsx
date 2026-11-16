'use client'

import { type ReactNode } from 'react'
import { Menu } from 'lucide-react'

interface HeaderProps {
  onMenuClick: () => void
  menuOpen: boolean
  title: string
  subtitle?: string
  icon?: ReactNode
}

export function Header({ onMenuClick, menuOpen, title, subtitle, icon }: HeaderProps) {
  return (
    <header className="sticky top-0 z-30 border-b border-border bg-card/95 backdrop-blur">
      <div className="flex min-h-24 items-center justify-between gap-4 px-4 py-4 md:px-8">
        <div className="flex min-w-0 items-center gap-3">
          <button
            type="button"
            onClick={onMenuClick}
            className="rounded-xl border border-border p-2.5 transition-colors hover:bg-secondary lg:hidden"
            aria-label="Abrir menu"
            aria-expanded={menuOpen}
            aria-controls="dashboard-navigation"
          >
            <Menu className="h-5 w-5" aria-hidden="true" />
          </button>
          {icon && <span aria-hidden="true" className="flex size-11 shrink-0 items-center justify-center rounded-2xl border border-primary/15 bg-primary/10 text-primary">{icon}</span>}
          <div className="min-w-0">
            <h1 className="text-xl font-semibold text-foreground">{title}</h1>
            {subtitle && <p className="mt-1 text-sm text-muted-foreground">{subtitle}</p>}
          </div>
        </div>
      </div>
    </header>
  )
}
