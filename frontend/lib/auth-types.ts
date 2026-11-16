export type UsuarioContexto = {
  id: number
  nome: string
  nome_usuario?: string
  email: string
  ativo: boolean
  perfil: string
  empresa: {
    id: number
    nome: string
    status: string
  }
  assinatura?: {
    id: number
    status: string
    plano_id: number
    codigo_plano: string
    nome_plano: string
    expira_em: string | null
    acesso_ativo: boolean
  } | null
  permissoes_plataforma?: string[]
}

export function temPermissaoPlataforma(usuario: unknown): boolean {
  if (typeof usuario !== 'object' || usuario === null) return false
  const u = usuario as { ativo?: unknown; permissoes_plataforma?: string[] | undefined }
  if (u.ativo === false) return false
  return Array.isArray(u.permissoes_plataforma) && u.permissoes_plataforma.includes('superadmin')
}

export function usuarioTemAcessoGlobal(usuario: unknown): boolean {
  return temPermissaoPlataforma(usuario)
}
