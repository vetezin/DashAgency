'use client'

import { ReactNode, useCallback, useState } from 'react'
import { usePathname } from 'next/navigation'
import { BarraLateral, obterIconePagina } from './sidebar'
import { Header } from './header'

interface DashboardLayoutProps {
  children: ReactNode
  title: string
  subtitle?: string
  icon?: ReactNode
}

export function DashboardLayout({ children, title, subtitle, icon }: DashboardLayoutProps) {
  const pathname = usePathname()
  const [barraLateralAberta, setBarraLateralAberta] = useState(false)
  const fecharBarraLateral = useCallback(() => setBarraLateralAberta(false), [])

  return (
    <div className="flex min-h-screen bg-background">
      <a href="#main-content" className="sr-only focus:not-sr-only focus:fixed focus:left-4 focus:top-4 focus:z-[60] focus:rounded-lg focus:bg-card focus:p-3">Pular para o conteúdo</a>
      <BarraLateral aberto={barraLateralAberta} aoFechar={fecharBarraLateral} />

      <div className="flex min-w-0 flex-1 flex-col">
        <Header
          onMenuClick={() => setBarraLateralAberta(true)}
          menuOpen={barraLateralAberta}
          title={title}
          subtitle={subtitle}
          icon={icon ?? obterIconePagina(pathname)}
        />

        <main id="main-content" className="dashboard-page-enter mx-auto w-full max-w-[1600px] flex-1 p-4 md:p-8">
          {children}
        </main>
      </div>
    </div>
  )
}
