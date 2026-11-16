'use client'

import { useEffect, useRef, useState } from 'react'
import { useRouter } from 'next/navigation'

import { DataTable } from '@/components/dashboard/data-table'
import { FilterBar } from '@/components/dashboard/filters'
import { Button } from '@/components/dashboard/buttons'
import { Input, Select, Textarea } from '@/components/dashboard/form-elements'
import { Modal } from '@/components/dashboard/modal'
import { EmptyState, ErrorState, LoadingState } from '@/components/dashboard/ui-states'
import { InfoRow } from '@/components/dashboard/page-components'
import {
  type AcaoAssinatura,
  type AssinaturaAdministrativa,
  type StatusAssinatura,
  ROTULO_ACAO,
  STATUS_ASSINATURA,
  acoesDisponiveis,
  alterarValidadeAssinatura,
  ativarAssinatura,
  classificarErro,
  comporInstante,
  decisaoErro,
  descricaoEfeito,
  deslocamentoLocal,
  exigeValidade,
  formatarInstante,
  listarAssinaturas,
  mensagemErro,
  obterAssinatura,
  reativarAssinatura,
  suspenderAssinatura,
  validarMotivo,
  validarValidade,
  validarVersao,
} from '@/lib/platform-administration'

import {
  BadgeAcesso,
  BadgeStatusAssinatura,
  CampoInstante,
  type PropsPlataforma,
  encerrarSessao,
  useListagemPlataforma,
} from './platform-administration'

type ComandoPendente = { assinatura: AssinaturaAdministrativa; acao: AcaoAssinatura }

const STATUS_FILTRO: StatusAssinatura[] = STATUS_ASSINATURA

export function PlatformSubscriptions({ aoPerderPermissao, apresentacaoAtiva = true }: PropsPlataforma & { apresentacaoAtiva?: boolean }) {
  const router = useRouter()
  const routerRef = useRef(router)
  routerRef.current = router
  const [empresaId, setEmpresaId] = useState('')
  const [status, setStatus] = useState<StatusAssinatura | ''>('')
  const [comando, setComando] = useState<ComandoPendente | null>(null)

  const empresaIdNumerica = empresaId.trim() === '' ? null : Number(empresaId.trim())
  const empresaIdInvalida = empresaIdNumerica !== null && (!Number.isInteger(empresaIdNumerica) || empresaIdNumerica <= 0)

  const listagem = useListagemPlataforma<AssinaturaAdministrativa>(
    (pagina) => listarAssinaturas({ empresa_id: empresaIdInvalida ? undefined : empresaIdNumerica, status }, pagina),
    JSON.stringify([empresaIdInvalida ? null : empresaIdNumerica, status]),
    aoPerderPermissao,
    !empresaIdInvalida,
  )

  const columns = [
    {
      key: 'empresa',
      label: 'Empresa',
      render: (assinatura: AssinaturaAdministrativa) => (
        <div>
          <p className="font-medium">{assinatura.empresa_nome}</p>
          <p className="text-xs text-muted-foreground">#{assinatura.empresa_id}</p>
        </div>
      ),
    },
    {
      key: 'plano',
      label: 'Plano',
      render: (assinatura: AssinaturaAdministrativa) => (
        <span className="text-sm">{assinatura.plano_codigo}</span>
      ),
    },
    {
      key: 'status',
      label: 'Situação',
      render: (assinatura: AssinaturaAdministrativa) => <BadgeStatusAssinatura status={assinatura.status} />,
    },
    {
      key: 'inicio',
      label: 'Início',
      render: (assinatura: AssinaturaAdministrativa) => (
        <span className="text-sm">{formatarInstante(assinatura.inicia_em)}</span>
      ),
    },
    {
      key: 'validade',
      label: 'Validade',
      render: (assinatura: AssinaturaAdministrativa) => (
        <span className="text-sm">{formatarInstante(assinatura.expira_em)}</span>
      ),
    },
    {
      key: 'acesso',
      label: 'Acesso',
      render: (assinatura: AssinaturaAdministrativa) => <BadgeAcesso permitido={assinatura.acesso_permitido} />,
    },
    {
      key: 'versao',
      label: 'Versão',
      render: (assinatura: AssinaturaAdministrativa) => (
        <span className="text-xs text-muted-foreground">v{assinatura.versao}</span>
      ),
    },
    {
      key: 'acoes',
      label: 'Ações',
      render: (assinatura: AssinaturaAdministrativa) => {
        const acoes = acoesDisponiveis(assinatura.status)
        if (acoes.length === 0) {
          return <span className="text-xs text-muted-foreground">Sem comandos disponíveis</span>
        }
        return (
          <div className="flex flex-wrap gap-2">
            {acoes.map((acao) => (
              <Button
                key={acao}
                type="button"
                size="sm"
                variant={acao === 'suspender' ? 'destructiveSoft' : 'outline'}
                onClick={() => setComando({ assinatura, acao })}
              >
                {ROTULO_ACAO[acao]}
              </Button>
            ))}
          </div>
        )
      },
    },
  ]

  return (
    <div className="space-y-4">
      <FilterBar
        searchValue={empresaId}
        onSearchChange={setEmpresaId}
        searchPlaceholder="Filtrar por ID da empresa"
        filters={[
          {
            label: 'Situação da assinatura',
            value: status,
            onChange: (valor) => setStatus(valor as StatusAssinatura | ''),
            options: [
              { value: '', label: 'Todas as assinaturas' },
              ...STATUS_FILTRO.map((item) => ({ value: item, label: item })),
            ],
          },
        ]}
      />

      {empresaIdInvalida && (
        <div role="alert" className="rounded-lg border border-destructive/30 bg-destructive/10 px-4 py-3 text-sm text-destructive">
          Informe um ID de empresa válido.
        </div>
      )}

      {listagem.erro && !listagem.carregando && (
        <div role="alert" className="rounded-lg border border-destructive/30 bg-destructive/10 px-4 py-3 text-sm text-destructive">
          {listagem.erro}
        </div>
      )}

      {empresaIdInvalida ? null : listagem.carregando ? (
        <LoadingState message="Carregando assinaturas..." />
      ) : listagem.erro ? (
        <ErrorState message={listagem.erro} onRetry={listagem.recarregar} />
      ) : listagem.itens.length === 0 ? (
        <EmptyState title="Nenhuma assinatura encontrada" descricao="Ajuste os filtros para ver outras assinaturas." />
      ) : (
        <DataTable
          columns={columns}
          data={listagem.itens}
          keyExtractor={(assinatura) => assinatura.id}
          paginacao={{
            pagina: listagem.pagina,
            tamanho: listagem.tamanho,
            totalItens: listagem.totalItens,
            totalPaginas: listagem.totalPaginas,
            onPageChange: listagem.irPara,
          }}
        />
      )}

      {comando && (
        <ModalComando
          key={`${comando.assinatura.id}-${comando.acao}`}
          comando={comando}
          apresentacaoAtiva={apresentacaoAtiva}
          aoFechar={() => { setComando(null); listagem.recarregar() }}
          aoConcluir={() => {
            setComando(null)
            listagem.recarregar()
          }}
          aoPerderPermissao={aoPerderPermissao}
          aoEncerrarSessao={() => encerrarSessao(routerRef.current)}
        />
      )}
    </div>
  )
}

function ModalComando({
  comando,
  apresentacaoAtiva = true,
  aoFechar,
  aoConcluir,
  aoPerderPermissao,
  aoEncerrarSessao,
}: {
  comando: ComandoPendente
  apresentacaoAtiva?: boolean
  aoFechar: () => void
  aoConcluir: () => void
  aoPerderPermissao?: () => void
  aoEncerrarSessao: () => void
}) {
  const { acao } = comando
  const [assinatura, setAssinatura] = useState(comando.assinatura)
  const [desatualizada, setDesatualizada] = useState(false)
  const [motivo, setMotivo] = useState('')
  const [validade, setValidade] = useState('')
  const [deslocamento, setDeslocamento] = useState(deslocamentoLocal())
  const [erro, setErro] = useState<string | null>(null)
  const [enviando, setEnviando] = useState(false)
  const erroRef = useRef<HTMLDivElement | null>(null)
  const trava = useRef(false)
  const ativo = useRef(true)
  useEffect(() => { ativo.current = true; return () => { ativo.current = false } }, [comando])
  const fechar = () => { if (!trava.current) aoFechar() }
  const acaoPermitida = acoesDisponiveis(assinatura.status).includes(acao)

  useEffect(() => {
    if (erro && apresentacaoAtiva) erroRef.current?.focus()
  }, [erro, apresentacaoAtiva])

  const precisaValidade = exigeValidade(acao)
  const vencida = assinatura.expira_em !== null && Date.parse(assinatura.expira_em) <= Date.now()
  const efeito = descricaoEfeito(acao, assinatura.status, vencida)

  async function confirmar() {
    if (trava.current || desatualizada || !acaoPermitida || !ativo.current || !apresentacaoAtiva) return
    setErro(null)

    let motivoNormalizado: string
    let versao: number
    let expiraEm: string | null = null
    try {
      motivoNormalizado = validarMotivo(motivo)
      versao = validarVersao(assinatura.versao)
      if (precisaValidade) {
        expiraEm = validarValidade(validade ? comporInstante(validade, deslocamento) : '')
      }
    } catch (falha) {
      setErro(falha instanceof Error ? falha.message : 'Revise os dados do comando.')
      return
    }

    trava.current = true
    setEnviando(true)
    try {
      if (acao === 'ativar') {
        await ativarAssinatura(assinatura.id, { motivo: motivoNormalizado, versao, expira_em: expiraEm as string })
      } else if (acao === 'suspender') {
        await suspenderAssinatura(assinatura.id, { motivo: motivoNormalizado, versao })
      } else if (acao === 'reativar') {
        await reativarAssinatura(assinatura.id, { motivo: motivoNormalizado, versao, expira_em: expiraEm as string })
      } else {
        await alterarValidadeAssinatura(assinatura.id, { motivo: motivoNormalizado, versao, expira_em: expiraEm as string })
      }
      if (ativo.current) aoConcluir()
    } catch (falha) {
      if (!ativo.current) return
      const decisao = decisaoErro(falha)
      if (decisao === 'encerrar_sessao') {
        aoEncerrarSessao()
        return
      }
      if (decisao === 'revogar_permissao') {
        aoPerderPermissao?.()
        aoFechar()
        return
      }
      if (classificarErro(falha) === 'conflito') {
        setDesatualizada(true)
        try {
          const atual = await obterAssinatura(assinatura.id)
          if (!ativo.current) return
          setAssinatura(atual)
          setDesatualizada(false)
          setErro(acoesDisponiveis(atual.status).includes(acao)
            ? 'Conflito: dados atualizados. Revise situação, validade, versão e efeito antes de confirmar novamente.'
            : 'Conflito: dados atualizados. Esta ação não está mais disponível. Feche e escolha uma nova ação na lista.')
        } catch (consultaErro) {
          if (!ativo.current) return
          const decisaoConsulta = decisaoErro(consultaErro)
          if (decisaoConsulta === 'encerrar_sessao') aoEncerrarSessao()
          else if (decisaoConsulta === 'revogar_permissao') { aoPerderPermissao?.(); aoFechar() }
          else setErro('Não foi possível atualizar o alvo. Feche e recarregue a lista antes de tentar novamente.')
        }
        return
      }
      setErro(mensagemErro(falha))
    } finally {
      trava.current = false
      if (ativo.current) setEnviando(false)
    }
  }

  return (
    <Modal isOpen={apresentacaoAtiva} onClose={fechar} title={ROTULO_ACAO[acao]} descricao={assinatura.empresa_nome} size="lg">
      <div className="space-y-4">
        <div className="rounded-lg border border-border bg-secondary/30 p-4">
          <InfoRow label="Empresa" value={assinatura.empresa_nome} />
          <InfoRow label="Assinatura" value={`#${assinatura.id} · plano ${assinatura.plano_codigo}`} />
          <InfoRow label="Situação atual" value={assinatura.status} />
          <InfoRow label="Validade atual" value={formatarInstante(assinatura.expira_em)} />
          <InfoRow label="Versão" value={`v${assinatura.versao}`} />
        </div>

        <div className="rounded-lg border border-primary/25 bg-primary/5 p-4 text-sm text-foreground">
          <p className="font-medium">Efeito da ação</p>
          <p className="mt-1">{efeito}</p>
        </div>

        <Textarea
          id="motivo-comando"
          label="Motivo"
          required
          maxLength={500}
          value={motivo}
          onChange={(event) => setMotivo(event.target.value)}
          placeholder="Registre o motivo da ação administrativa."
        />

        {precisaValidade && (
          <CampoInstante
            id="validade-comando"
            label="Nova validade"
            valor={validade}
            deslocamento={deslocamento}
            aoMudar={(valor, novoDeslocamento) => {
              setValidade(valor)
              setDeslocamento(novoDeslocamento)
            }}
          />
        )}

        {erro && (
          <div
            ref={erroRef}
            role="alert"
            tabIndex={-1}
            className="rounded-lg border border-destructive/30 bg-destructive/10 px-4 py-3 text-sm text-destructive focus:outline-none focus:ring-2 focus:ring-destructive"
          >
            {erro}
          </div>
        )}

        <div className="flex justify-end gap-3 pt-2">
          <Button type="button" variant="outline" onClick={fechar} disabled={enviando}>
            Cancelar
          </Button>
          <Button type="button" onClick={confirmar} isLoading={enviando} disabled={desatualizada || !acaoPermitida}>
            {enviando ? 'Enviando...' : 'Confirmar ação'}
          </Button>
        </div>
      </div>
    </Modal>
  )
}
