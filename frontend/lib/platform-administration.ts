import { type Pagina, carregarTodasPaginas } from './pagination'
import { apiRequest } from './api'
import { temPermissaoPlataforma } from './auth-types'

export type StatusEmpresa = 'ativo' | 'inativo' | 'bloqueado'
export type StatusAssinatura = 'pendente' | 'ativo' | 'expirado' | 'cancelado' | 'avaliacao' | 'suspenso'
export type AcaoAuditoria =
  | 'ativar'
  | 'suspender'
  | 'reativar'
  | 'alterar_validade'
  | 'conceder_superadmin'
  | 'revogar_superadmin'

export const STATUS_EMPRESA: StatusEmpresa[] = ['ativo', 'inativo', 'bloqueado']
export const STATUS_ASSINATURA: StatusAssinatura[] = ['pendente', 'ativo', 'expirado', 'cancelado', 'avaliacao', 'suspenso']
export const ACOES_AUDITORIA: AcaoAuditoria[] = ['ativar', 'suspender', 'reativar', 'alterar_validade', 'conceder_superadmin', 'revogar_superadmin']

export type AcaoAssinatura = 'ativar' | 'suspender' | 'reativar' | 'validade'

export const ACOES_ASSINATURA: AcaoAssinatura[] = ['ativar', 'suspender', 'reativar', 'validade']

export const ROTULO_ACAO: Record<AcaoAssinatura, string> = {
  ativar: 'Ativar assinatura',
  suspender: 'Suspender assinatura',
  reativar: 'Reativar assinatura',
  validade: 'Alterar validade',
}

/** Comandos aceitos pelo backend conforme o status atual da assinatura. */
export function acoesDisponiveis(status: StatusAssinatura): AcaoAssinatura[] {
  switch (status) {
    case 'pendente':
      return ['ativar', 'validade']
    case 'ativo':
      return ['suspender', 'validade']
    case 'suspenso':
    case 'expirado':
      return ['reativar', 'validade']
    case 'cancelado':
    case 'avaliacao':
      return []
  }
}

/** Somente suspender dispensa prazo; os demais comandos exigem validade futura explicita. */
export function exigeValidade(acao: AcaoAssinatura): boolean {
  return acao !== 'suspender'
}

/** Efeito real do comando, incluindo os casos em que o acesso muda por regra temporal. */
export function descricaoEfeito(acao: AcaoAssinatura, status: StatusAssinatura, vencida: boolean): string {
  switch (acao) {
    case 'ativar':
      return 'A assinatura passa de pendente para ativa, preservando o inicio existente (ou iniciando agora se ausente) e recebendo nova validade. Inicio futuro e rejeitado. O acesso depende tambem da situacao da empresa.'
    case 'suspender':
      return 'A assinatura passa de ativa para suspensa e a empresa perde o acesso. O prazo vigente e preservado.'
    case 'reativar':
      return 'A assinatura volta para ativa, preservando o inicio existente e recebendo nova validade. O acesso depende tambem da situacao da empresa.'
    case 'validade':
      if (status === 'expirado') {
        return 'Somente o prazo muda. A assinatura expirada continua bloqueada ate uma reativacao explicita.'
      }
      if (status === 'ativo' && vencida) {
        return 'Somente o prazo muda; status e inicio sao preservados. O acesso exige empresa ativa, inicio ausente ou ja alcancado e validade futura.'
      }
      return 'Somente o prazo de validade muda. O status da assinatura nao muda.'
  }
}

export type AssinaturaAdministrativa = {
  id: number
  empresa_id: number
  empresa_nome: string
  empresa_status: StatusEmpresa
  plano_id: number
  plano_codigo: string
  status: StatusAssinatura
  inicia_em: string | null
  expira_em: string | null
  acesso_permitido: boolean
  versao: number
  auditoria_id: number | null
}

export type EmpresaAdministrativa = {
  id: number
  nome: string
  status: StatusEmpresa
  assinatura: AssinaturaAdministrativa | null
}

export type AuditoriaPlataforma = {
  id: number
  ator_usuario_id: number | null
  ator_operacional: string | null
  empresa_id: number | null
  assinatura_id: number | null
  usuario_alvo_id: number | null
  acao: AcaoAuditoria
  motivo: string
  ocorrido_em: string
  antes: Record<string, unknown> | null
  depois: Record<string, unknown> | null
  versao_anterior: number | null
  versao_posterior: number | null
}

export type FiltroEmpresas = { busca?: string; status_empresa?: StatusEmpresa | ''; status_assinatura?: StatusAssinatura | '' }
export type FiltroAssinaturas = { empresa_id?: number | null; status?: StatusAssinatura | '' }
export type FiltroAuditoria = {
  empresa_id?: number | null
  ator_usuario_id?: number | null
  acao?: AcaoAuditoria | ''
  inicio?: string | null
  fim?: string | null
}

export type ComandoAssinatura = { motivo: string; versao: number }
export type ComandoAssinaturaComValidade = ComandoAssinatura & { expira_em: string }

const TAMANHO_MAXIMO = 100
const DATA_COM_FUSO = /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}(:\d{2})?([+-]\d{2}:\d{2}|Z)$/

function paginacao(pagina: number, tamanho: number) {
  if (!Number.isInteger(pagina) || pagina < 1) throw new Error('Pagina invalida. A pagina comeca em 1.')
  if (!Number.isInteger(tamanho) || tamanho < 1 || tamanho > TAMANHO_MAXIMO) {
    throw new Error(`Tamanho de pagina invalido. Informe um valor entre 1 e ${TAMANHO_MAXIMO}.`)
  }
  return { pagina, tamanho }
}

function parametros(base: URLSearchParams, filtros: Record<string, string | number | null | undefined>) {
  for (const [chave, valor] of Object.entries(filtros)) {
    if (valor === null || valor === undefined || valor === '') continue
    base.set(chave, String(valor))
  }
}

export function listarEmpresas(filtros: FiltroEmpresas = {}, pagina = 1, tamanho = 20): Promise<Pagina<EmpresaAdministrativa>> {
  const { pagina: p, tamanho: t } = paginacao(pagina, tamanho)
  const params = new URLSearchParams()
  parametros(params, { busca: filtros.busca?.trim(), status_empresa: filtros.status_empresa, status_assinatura: filtros.status_assinatura })
  params.set('page', String(p))
  params.set('size', String(t))
  return apiRequest<Pagina<EmpresaAdministrativa>>(`/administracao/empresas?${params.toString()}`)
}

export function listarAssinaturas(filtros: FiltroAssinaturas = {}, pagina = 1, tamanho = 20): Promise<Pagina<AssinaturaAdministrativa>> {
  const { pagina: p, tamanho: t } = paginacao(pagina, tamanho)
  const params = new URLSearchParams()
  parametros(params, { empresa_id: filtros.empresa_id, status: filtros.status })
  params.set('page', String(p))
  params.set('size', String(t))
  return apiRequest<Pagina<AssinaturaAdministrativa>>(`/administracao/assinaturas?${params.toString()}`)
}

export function obterAssinatura(id: number): Promise<AssinaturaAdministrativa> {
  if (!Number.isSafeInteger(id) || id <= 0) throw new Error('Assinatura invalida.')
  return apiRequest<AssinaturaAdministrativa>(`/administracao/assinaturas/${id}`)
}

export function listarAuditoria(filtros: FiltroAuditoria = {}, pagina = 1, tamanho = 20): Promise<Pagina<AuditoriaPlataforma>> {
  const { pagina: p, tamanho: t } = paginacao(pagina, tamanho)
  const params = new URLSearchParams()
  parametros(params, {
    empresa_id: filtros.empresa_id,
    ator_usuario_id: filtros.ator_usuario_id,
    acao: filtros.acao,
    inicio: filtros.inicio,
    fim: filtros.fim,
  })
  params.set('page', String(p))
  params.set('size', String(t))
  return apiRequest<Pagina<AuditoriaPlataforma>>(`/administracao/auditoria?${params.toString()}`)
}

export function listarTodasEmpresas(filtros: FiltroEmpresas = {}): Promise<EmpresaAdministrativa[]> {
  return carregarTodasPaginas((pagina) => listarEmpresas(filtros, pagina, TAMANHO_MAXIMO))
}

export function listarTodasAssinaturas(filtros: FiltroAssinaturas = {}): Promise<AssinaturaAdministrativa[]> {
  return carregarTodasPaginas((pagina) => listarAssinaturas(filtros, pagina, TAMANHO_MAXIMO))
}

export function validarMotivo(motivo: string): string {
  const texto = motivo?.trim() ?? ''
  if (texto.length === 0) throw new Error('Informe o motivo da acao.')
  if (texto.length > 500) throw new Error('O motivo deve ter no maximo 500 caracteres.')
  return texto
}

export function validarVersao(versao: number): number {
  if (!Number.isInteger(versao) || versao < 0) throw new Error('Versao invalida. Recarregue os dados e tente novamente.')
  return versao
}

export function validarValidade(expiraEm: string | null | undefined): string {
  const texto = expiraEm?.trim() ?? ''
  if (!texto) throw new Error('Informe a validade da assinatura. Nao existe assinatura sem prazo.')
  if (!DATA_COM_FUSO.test(texto)) throw new Error('Informe a validade com fuso explicito (ex.: 2099-01-01T00:00:00-03:00).')
  const instante = Date.parse(texto)
  if (Number.isNaN(instante)) throw new Error('Validade invalida. Use o formato de data e hora do navegador.')
  if (instante <= Date.now()) throw new Error('A validade deve ser um instante futuro.')
  return texto
}

function comandoSemValidade(comando: ComandoAssinatura) {
  return { motivo: validarMotivo(comando.motivo), versao: validarVersao(comando.versao) }
}

function comandoComValidade(comando: ComandoAssinaturaComValidade) {
  return { ...comandoSemValidade(comando), expira_em: validarValidade(comando.expira_em) }
}

function enviarComando(acao: string, assinaturaId: number, corpo: Record<string, unknown>): Promise<AssinaturaAdministrativa> {
  if (!Number.isInteger(assinaturaId) || assinaturaId <= 0) throw new Error('Assinatura invalida.')
  return apiRequest<AssinaturaAdministrativa>(`/administracao/assinaturas/${assinaturaId}/${acao}`, {
    method: 'POST',
    body: JSON.stringify(corpo),
  })
}

export function ativarAssinatura(assinaturaId: number, comando: ComandoAssinaturaComValidade): Promise<AssinaturaAdministrativa> {
  return enviarComando('ativar', assinaturaId, comandoComValidade(comando))
}

export function suspenderAssinatura(assinaturaId: number, comando: ComandoAssinatura): Promise<AssinaturaAdministrativa> {
  return enviarComando('suspender', assinaturaId, comandoSemValidade(comando))
}

export function reativarAssinatura(assinaturaId: number, comando: ComandoAssinaturaComValidade): Promise<AssinaturaAdministrativa> {
  return enviarComando('reativar', assinaturaId, comandoComValidade(comando))
}

export function alterarValidadeAssinatura(assinaturaId: number, comando: ComandoAssinaturaComValidade): Promise<AssinaturaAdministrativa> {
  return enviarComando('validade', assinaturaId, comandoComValidade(comando))
}

export const DESLOCAMENTOS = ['-12:00', '-08:00', '-05:00', '-03:00', '-02:00', '00:00', '+01:00', '+02:00', '+05:30', '+09:00', '+10:00']

export function deslocamentoLocal(): string {
  const minutos = new Date().getTimezoneOffset()
  const sinal = minutos <= 0 ? '+' : '-'
  const absoluto = Math.abs(minutos)
  return `${sinal}${String(Math.floor(absoluto / 60)).padStart(2, '0')}:${String(absoluto % 60).padStart(2, '0')}`
}

export function comporInstante(valor: string, deslocamento: string): string {
  const normalizado = valor.length === 16 ? `${valor}:00` : valor
  return `${normalizado}${deslocamento === '00:00' ? '+00:00' : deslocamento}`
}

export function formatarInstante(iso: string | null | undefined): string {
  if (!iso) return 'Sem prazo'
  const data = new Date(iso)
  if (Number.isNaN(data.getTime())) return iso
  const texto = new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'short', timeZone: 'UTC' }).format(data)
  return `${texto} (UTC)`
}

export type ContextoAcessoPlataforma = {
  usuario: unknown
  carregando: boolean
  negado: boolean
}

/**
 * A secao global so existe com contexto valido e concessao de plataforma. Sem contexto carregado
 * ou com privilegio revogado por 403, a secao nao aparece.
 */
export function podeVerAdministracao(contexto: ContextoAcessoPlataforma): boolean {
  if (contexto.negado || contexto.carregando) return false
  if (contexto.usuario === null || contexto.usuario === undefined) return false
  return temPermissaoPlataforma(contexto.usuario)
}

export type ClassificacaoErro = 'sessao' | 'permissao' | 'assinatura' | 'conflito' | 'validacao' | 'generico'
export function classificarErro(error: unknown): ClassificacaoErro {
  const status = (error as { status?: number } | null)?.status
  const codigo = (error as { codigo?: string } | null)?.codigo
  if (status === 401) return 'sessao'
  if (status === 403) return codigo === 'ASSINATURA_BLOQUEADA' ? 'assinatura' : 'permissao'
  if (status === 409) return 'conflito'
  if (status === 422) return 'validacao'
  return 'generico'
}

export type DecisaoErro = 'encerrar_sessao' | 'revogar_permissao' | 'manter_sessao'

/**
 * Regra de erro da area administrativa: 401 encerra a sessao, 403 de privilegio esconde a secao
 * sem derrubar o token e 403 de assinatura bloqueada apenas informa o estado da assinatura.
 */
export function decisaoErro(error: unknown): DecisaoErro {
  const classificacao = classificarErro(error)
  if (classificacao === 'sessao') return 'encerrar_sessao'
  if (classificacao === 'permissao') return 'revogar_permissao'
  return 'manter_sessao'
}

/** Mensagem presented ao operador, sem expor detalhe de outros tenants. */
export function mensagemErro(error: unknown, padrao = 'Nao foi possivel concluir a operacao.'): string {
  const status = (error as { status?: number } | null)?.status
  const codigo = (error as { codigo?: string } | null)?.codigo
  if (status === 401) return 'Sua sessao expirou. Entre novamente.'
  if (status === 403 && codigo === 'ASSINATURA_BLOQUEADA') {
    return 'A assinatura desta empresa nao permite a operacao. Regularize a assinatura antes de tentar de novo.'
  }
  if (status === 403) return 'Voce nao tem permissao de plataforma para esta operacao.'
  if (status === 409) return 'O dado mudou antes da sua confirmacao. Recarregue e confirme de novo.'
  if (status === 422) return 'Dados invalidos. Revise o motivo e a validade informados.'
  const mensagem = (error as { message?: string } | null)?.message
  return mensagem && mensagem.trim().length > 0 ? mensagem : padrao
}
