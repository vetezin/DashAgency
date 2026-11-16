type ApiErrorDetail =
  | string
  | Array<{
      mensagem?: string
      localizacao?: Array<string | number>
    }>

export class ApiError extends Error {
  constructor(
    message: string,
    public readonly status: number,
    public readonly codigo?: string,
  ) {
    super(message)
  }
}

function getErrorMessage(detail: ApiErrorDetail | undefined): string {
  if (typeof detail === 'string') {
    return detail
  }

  if (Array.isArray(detail) && detail[0]?.mensagem) {
    return detail[0].mensagem
  }

  return 'Nao foi possivel concluir a operacao.'
}

export async function apiRequest<T>(path: string, options: RequestInit = {}): Promise<T> {
  const token = localStorage.getItem('auth_token')
  const headers = new Headers(options.headers)
  headers.set('Content-Type', 'application/json')

  if (token) {
    headers.set('Authorization', `Bearer ${token}`)
  }

  const response = await fetch(`/backend-api/api${path}`, {
    ...options,
    headers,
  })

  if (!response.ok) {
    if (response.status === 401 && token && localStorage.getItem('auth_token') === token && typeof window !== 'undefined') {
      window.dispatchEvent(new Event('sessao-expirada'))
    }
    const body = (await response.json().catch(() => null)) as { detalhe?: ApiErrorDetail; codigo?: string } | null
    if (response.status === 403 && body?.codigo === 'ASSINATURA_BLOQUEADA' && typeof window !== 'undefined') {
      window.dispatchEvent(new Event('assinatura-bloqueada'))
    }
    throw new ApiError(getErrorMessage(body?.detalhe), response.status, body?.codigo)
  }

  if (response.status === 204) {
    return undefined as T
  }

  return response.json() as Promise<T>
}
