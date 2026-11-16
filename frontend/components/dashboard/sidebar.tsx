'use client'

import { useEffect, useLayoutEffect, useRef, useState } from 'react'
import { CalendarDays, ChevronsLeft, Palette, X } from 'lucide-react'
import { ControleTema } from './preferencias-tema'
import Link from 'next/link'
import { usePathname } from 'next/navigation'

const itensMenu = [
  {
    label: 'Principal',
    items: [
      { nome: 'Dashboard', href: '/dashboard', icon: 'dashboard' },
      { nome: 'Clientes', href: '/dashboard/clientes', icon: 'people' },
      { nome: 'Projetos', href: '/dashboard/projetos', icon: 'folder' },
      { nome: 'Agenda', href: '/dashboard/agenda', icon: 'calendar' },
    ]
  },
  {
    label: 'Comercial',
    items: [
      { nome: 'Orçamentos', href: '/dashboard/orcamentos', icon: 'clipboard' },
      { nome: 'Serviços', href: '/dashboard/servicos', icon: 'briefcase' },
    ]
  },
  {
    label: 'Financeiro',
    items: [
      { nome: 'Receitas', href: '/dashboard/receitas', icon: 'trending-up' },
      { nome: 'Despesas', href: '/dashboard/despesas', icon: 'trending-down' },
      { nome: 'Categorias', href: '/dashboard/categorias', icon: 'tag' },
    ]
  },
  {
    label: 'Análise',
    items: [
      { nome: 'Relatórios', href: '/dashboard/relatorios', icon: 'chart' },
    ]
  },
  {
    label: 'Sistema',
    items: [
      { nome: 'Configurações', href: '/dashboard/configuracoes', icon: 'settings' },
    ]
  }
]

export function obterIconePagina(pathname: string) {
  if (pathname === '/dashboard/guia-estilo') return <Palette className="w-5 h-5" strokeWidth={1.5} />
  const item = itensMenu.flatMap(section => section.items).find(item =>
    pathname === item.href || (item.href !== '/dashboard' && pathname.startsWith(`${item.href}/`)),
  )
  return item ? obterIcone(item.icon) : null
}

function obterIcone(icon: string) {
  switch (icon) {
    case 'calendar':
      return <CalendarDays className="w-5 h-5" strokeWidth={1.5} />
    case 'dashboard':
      return (
        <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
          <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M4 6a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2H6a2 2 0 01-2-2V6zM14 6a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2h-2a2 2 0 01-2-2V6zM4 16a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2H6a2 2 0 01-2-2v-2zM14 16a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2h-2a2 2 0 01-2-2v-2z" />
        </svg>
      )
    case 'people':
      return (
        <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
          <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M17 20h5v-2a3 3 0 00-5.356-1.857M17 20H7m10 0v-2c0-.656-.126-1.283-.356-1.857M7 20H2v-2a3 3 0 015.356-1.857M7 20v-2c0-.656.126-1.283.356-1.857m0 0a5.002 5.002 0 019.288 0M15 7a3 3 0 11-6 0 3 3 0 016 0zm6 3a2 2 0 11-4 0 2 2 0 014 0zM7 10a2 2 0 11-4 0 2 2 0 014 0z" />
        </svg>
      )
    case 'folder':
      return (
        <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
          <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M3 7v10a2 2 0 002 2h14a2 2 0 002-2V9a2 2 0 00-2-2h-6l-2-2H5a2 2 0 00-2 2z" />
        </svg>
      )
    case 'clipboard':
      return (
        <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
          <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M9 5H7a2 2 0 00-2 2v12a2 2 0 002 2h10a2 2 0 002-2V7a2 2 0 00-2-2h-2m-4 0a2 2 0 002 2h0a2 2 0 002-2m-4 0a2 2 0 012-2h2a2 2 0 012 2m-4 0h4m-6 7h8m-8 4h5" />
        </svg>
      )
    case 'briefcase':
      return (
        <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
          <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M8 7V5a2 2 0 012-2h4a2 2 0 012 2v2m3 0H5a2 2 0 00-2 2v8a2 2 0 002 2h14a2 2 0 002-2V9a2 2 0 00-2-2zM3 12h18M10 12v2h4v-2" />
        </svg>
      )
    case 'trending-up':
      return (
        <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
          <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M13 7h8m0 0v8m0-8l-8 8-4-4-6 6" />
        </svg>
      )
    case 'trending-down':
      return (
        <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
          <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M13 17h8m0 0V9m0 8l-8-8-4 4-6-6" />
        </svg>
      )
    case 'tag':
      return (
        <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
          <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M7 7h.01M7 3h5c.512 0 1.024.195 1.414.586l7 7a2 2 0 010 2.828l-7 7a2 2 0 01-2.828 0l-7-7A1.994 1.994 0 013 12V7a4 4 0 014-4z" />
        </svg>
      )
    case 'chart':
      return (
        <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
          <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M9 19v-6a2 2 0 00-2-2H5a2 2 0 00-2 2v6a2 2 0 002 2h2a2 2 0 002-2zm0 0V9a2 2 0 012-2h2a2 2 0 012 2v10m-6 0a2 2 0 002 2h2a2 2 0 002-2m0 0V5a2 2 0 012-2h2a2 2 0 012 2v14a2 2 0 01-2 2h-2a2 2 0 01-2-2z" />
        </svg>
      )
    case 'settings':
      return (
        <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
          <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M10.325 4.317c.426-1.756 2.924-1.756 3.35 0a1.724 1.724 0 002.573 1.066c1.543-.94 3.31.826 2.37 2.37a1.724 1.724 0 001.065 2.572c1.756.426 1.756 2.924 0 3.35a1.724 1.724 0 00-1.066 2.573c.94 1.543-.826 3.31-2.37 2.37a1.724 1.724 0 00-2.572 1.065c-.426 1.756-2.924 1.756-3.35 0a1.724 1.724 0 00-2.573-1.066c-1.543.94-3.31-.826-2.37-2.37a1.724 1.724 0 00-1.065-2.572c-1.756-.426-1.756-2.924 0-3.35a1.724 1.724 0 001.066-2.573c-.94-1.543.826-3.31 2.37-2.37.996.608 2.296.07 2.572-1.065z" />
          <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M15 12a3 3 0 11-6 0 3 3 0 016 0z" />
        </svg>
      )
    default:
      return null
  }
}

interface PropriedadesBarraLateral {
  aberto: boolean
  aoFechar: () => void
}

export function BarraLateral({ aberto, aoFechar }: PropriedadesBarraLateral) {
  const pathname = usePathname()
  const sidebarRef = useRef<HTMLElement>(null)
  const [nome, setNome] = useState('')
  const [empresa, setEmpresa] = useState('')
  const [expandido, setExpandido] = useState(true)
  const [animarLargura, setAnimarLargura] = useState(false)

  useLayoutEffect(() => {
    try {
      const usuario = JSON.parse(localStorage.getItem('auth_user') ?? 'null')
      if (typeof usuario?.nome === 'string') setNome(usuario.nome)
      if (typeof usuario?.empresa?.nome === 'string') setEmpresa(usuario.empresa.nome)
      setExpandido(localStorage.getItem('sidebar_expandida') !== 'fechada')
    } catch {
      // A sessão é validada pelo guard; nome é apenas apresentação.
    }
  }, [])

  function alternarExpansao() {
    setAnimarLargura(true)
    setExpandido((valorAtual) => {
      localStorage.setItem('sidebar_expandida', valorAtual ? 'fechada' : 'aberta')
      return !valorAtual
    })
  }

  useEffect(() => {
    const desktop = window.matchMedia('(min-width: 1024px)')
    if (!aberto || desktop.matches) return
    const handleBreakpoint = () => {
      if (desktop.matches) aoFechar()
    }
    desktop.addEventListener('change', handleBreakpoint)
    const previousFocus = document.activeElement as HTMLElement | null
    const previousOverflow = document.body.style.overflow
    document.body.style.overflow = 'hidden'
    const controls = () => Array.from(sidebarRef.current?.querySelectorAll<HTMLElement>('a[href], button:not([disabled])') ?? [])
    controls()[0]?.focus()
    const handleKey = (event: KeyboardEvent) => {
      if (event.key === 'Escape') aoFechar()
      if (event.key !== 'Tab') return
      const items = controls()
      const first = items[0]
      const last = items[items.length - 1]
      if (event.shiftKey && document.activeElement === first) {
        event.preventDefault()
        last?.focus()
      } else if (!event.shiftKey && document.activeElement === last) {
        event.preventDefault()
        first?.focus()
      }
    }
    document.addEventListener('keydown', handleKey)
    return () => {
      desktop.removeEventListener('change', handleBreakpoint)
      document.removeEventListener('keydown', handleKey)
      document.body.style.overflow = previousOverflow
      if (!desktop.matches) previousFocus?.focus()
    }
  }, [aberto, aoFechar])

  const handleLogout = () => {
    localStorage.removeItem('auth_token')
    localStorage.removeItem('auth_user')
    aoFechar()
    window.location.assign('/login')
  }

  return (
    <>
      {/* Overlay mobile */}
      {aberto && (
        <div
          className="fixed inset-0 bg-black/50 z-40 lg:hidden"
          onClick={aoFechar}
        />
      )}

      {/* BarraLateral */}
      <aside ref={sidebarRef} id="dashboard-navigation" aria-label="Menu principal" className={`
        fixed top-0 left-0 z-50 flex h-dvh w-72 max-w-[calc(100vw-2rem)] flex-col bg-sidebar text-sidebar-foreground border-r border-sidebar-border
        transform ${animarLargura ? 'transition-[transform,visibility,width]' : 'transition-[transform,visibility]'} duration-200 ease-in-out
        lg:sticky lg:shrink-0 lg:self-start lg:visible lg:translate-x-0
        ${aberto ? 'visible translate-x-0' : 'invisible -translate-x-full'}
        ${expandido ? 'lg:w-60' : 'lg:w-[4.5rem]'}
      `}>
        {/* Cabeçalho: conta e empresa */}
        <div className={`
          flex flex-col gap-3 border-b border-sidebar-border px-4 py-3.5
          ${expandido ? '' : 'lg:items-center lg:px-2'}
        `}>
          <div className={`
            flex items-center gap-2.5
            ${expandido ? '' : 'lg:flex-col lg:gap-2'}
          `}>
            <div className={`min-w-0 flex-1 ${expandido ? '' : 'lg:hidden'}`}>
              <p className="truncate text-[10px] uppercase tracking-[0.14em] text-sidebar-foreground/55">Minha conta</p>
              <p className="truncate text-sm font-medium leading-tight" title={nome}>{nome || 'Usuário'}</p>
              <p className="min-h-4 truncate text-xs text-sidebar-foreground/60" title={empresa}>{empresa || '\u00a0'}</p>
            </div>
            <button
              type="button"
              onClick={alternarExpansao}
              aria-label={expandido ? 'Recolher menu' : 'Expandir menu'}
              aria-expanded={expandido}
              className="hidden h-9 w-9 shrink-0 items-center justify-center rounded-lg text-sidebar-foreground/70 transition-colors hover:bg-sidebar-accent hover:text-sidebar-foreground lg:flex"
            >
              <ChevronsLeft className={`h-4 w-4 transition-transform duration-200 ${expandido ? '' : 'rotate-180'}`} aria-hidden="true" />
            </button>
            <button type="button" aria-label="Fechar menu" onClick={aoFechar} className="rounded-lg p-2 hover:bg-sidebar-accent lg:hidden">
              <X className="h-5 w-5" aria-hidden="true" />
            </button>
          </div>

          {/* Tema em linha própria, abaixo do nome */}
          <div className={expandido ? '' : 'lg:flex lg:justify-center'}>
            <ControleTema compacto={!expandido} />
          </div>
        </div>

        {/* Menu */}
        <div className="flex min-h-0 flex-1 flex-col">
          <nav className="flex-1 overflow-y-auto p-4 space-y-6">
            {itensMenu.map((section) => (
              <div key={section.label}>
                <span className={`px-3 text-[10px] font-semibold text-sidebar-foreground/55 uppercase tracking-[0.14em] ${expandido ? '' : 'lg:hidden'}`}>
                  {section.label}
                </span>
                <ul className="mt-2 space-y-1">
                  {section.items.map((item) => {
                    const isActive = pathname === item.href || (item.href !== '/dashboard' && pathname.startsWith(`${item.href}/`))
                    return (
                      <li key={item.nome}>
                        <Link
                          href={item.href}
                          aria-current={isActive ? 'page' : undefined}
                          onClick={aoFechar}
                          title={expandido ? undefined : item.nome}
                          className={`
                            flex items-center gap-3 px-3 py-2.5 rounded-lg text-sm font-medium
                            transition-colors duration-200
                            ${expandido ? '' : 'lg:justify-center lg:px-0'}
                            ${isActive
                              ? 'bg-primary text-primary-foreground shadow-sm shadow-black/10'
                              : 'text-sidebar-foreground/70 hover:bg-sidebar-accent hover:text-sidebar-foreground'
                            }
                          `}
                        >
                          {obterIcone(item.icon)}
                          <span className={expandido ? '' : 'lg:hidden'}>{item.nome}</span>
                        </Link>
                      </li>
                    )
                  })}
                </ul>
              </div>
            ))}
          </nav>

          <div className="border-t border-sidebar-border p-4">
            <button
              type="button"
              onClick={handleLogout}
              className={`
                flex items-center gap-3 rounded-lg px-3 py-2.5 text-sm font-medium text-sidebar-foreground/70 transition-colors duration-200 hover:bg-sidebar-accent hover:text-sidebar-foreground
                ${expandido ? 'w-full' : 'lg:w-full lg:justify-center lg:px-0'}
              `}
            >
              <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path
                  strokeLinecap="round"
                  strokeLinejoin="round"
                  strokeWidth={1.5}
                  d="M17 16l4-4m0 0l-4-4m4 4H9m4 4v1a2 2 0 01-2 2H6a2 2 0 01-2-2V7a2 2 0 012-2h5a2 2 0 012 2v1"
                />
              </svg>
              <span className={expandido ? '' : 'lg:hidden'}>Sair</span>
            </button>
          </div>
        </div>
      </aside>
    </>
  )
}
