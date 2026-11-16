import { ReactNode } from 'react'

import { DashboardAuthGuard } from '@/components/auth/dashboard-auth-guard'
import { PreferenciasTema } from '@/components/dashboard/preferencias-tema'


export default function DashboardRouteLayout({ children }: { children: ReactNode }) {
  return <DashboardAuthGuard><PreferenciasTema>{children}</PreferenciasTema></DashboardAuthGuard>
}
