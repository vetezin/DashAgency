'use client'

import { useEffect, useRef, useState, type FormEvent, type CSSProperties } from 'react'
import { ArrowLeft, CalendarDays, ChevronLeft, ChevronRight, Clock3, Folder, Plus, Trash2, Users } from 'lucide-react'
import { DashboardLayout } from '@/components/dashboard/layout'
import { Button, IconButton } from '@/components/dashboard/buttons'
import { Dialog, DialogContent, DialogHeader, DialogTitle, DialogDescription } from '@/components/ui/dialog'
import { Popover, PopoverContent, PopoverTrigger } from '@/components/ui/popover'
import { chaveData, diasCalendario } from '@/lib/agenda-datas'
import { listarCompromissos, criarCompromisso, atualizarCompromisso, excluirCompromisso, tiposCompromisso, type Compromisso, type CompromissoPayload, type TipoCompromisso } from '@/lib/agenda'
import { listClientsCompletos, type Client } from '@/lib/clients'
import { listProjectsCompletos, type Project } from '@/lib/projects'
import { ApiError } from '@/lib/api'
import { useUsuarioAtual } from '@/components/auth/dashboard-auth-guard'
import styles from './agenda.module.css'

const cores: Record<TipoCompromisso, string> = { geral: 'var(--muted-foreground)', reuniao: 'var(--primary)', producao: 'var(--chart-5)', entrega: 'var(--success)', atendimento: 'var(--chart-2)', interno: 'var(--chart-4)' }
const campo = 'mt-2 w-full rounded-lg border border-border bg-input px-3 py-2.5 text-sm focus:outline-none focus:ring-2 focus:ring-ring'
const dataExtensa = (data: Date) => data.toLocaleDateString('pt-BR', { weekday: 'long', day: 'numeric', month: 'long' })

export default function AgendaPage() {
  const [hoje, setHoje] = useState(() => new Date())
  const [mes, setMes] = useState(() => new Date(hoje.getFullYear(), hoje.getMonth(), 1))
  const [diaAberto, setDiaAberto] = useState<Date | null>(null)
  const usuario = useUsuarioAtual()
  const podeEscrever = usuario?.perfil === 'proprietario' || usuario?.perfil === 'administrador'
  const [compromissos, setCompromissos] = useState<Compromisso[]>([])
  const [editando, setEditando] = useState<Compromisso | null>(null)
  const [clientes, setClientes] = useState<Client[]>([])
  const [projetos, setProjetos] = useState<Project[]>([])
  const [carregando, setCarregando] = useState(true)
  const [erroCarga, setErroCarga] = useState('')
  const [carregandoVinculos, setCarregandoVinculos] = useState(true)
  const [erroVinculos, setErroVinculos] = useState('')
  const [tentativa, setTentativa] = useState(0)
  const [tentativaVinculos, setTentativaVinculos] = useState(0)
  const [salvando, setSalvando] = useState(false)
  const [erroRemocao, setErroRemocao] = useState('')
  const enviando = useRef(false)
  const [formulario, setFormulario] = useState(false)
  const [remover, setRemover] = useState<Compromisso | null>(null)
  const [cliente, setCliente] = useState('')
  const [projeto, setProjeto] = useState('')
  const [diaInteiro, setDiaInteiro] = useState(false)
  const [erro, setErro] = useState('')
  const [aviso, setAviso] = useState('')
  const chaveMes = chaveData(mes).slice(0, 7)
  const chaveHoje = chaveData(hoje)
  const diaPassado = !!diaAberto && chaveData(diaAberto) < chaveHoje
  const podeCriarNoDia = podeEscrever && !!diaAberto && !diaPassado
  const eventosMes = compromissos.filter(item => item.data.startsWith(chaveMes))
  const eventosDia = compromissos.filter(item => item.data === chaveData(diaAberto ?? hoje)).sort((a, b) => (a.hora_inicio ?? '').localeCompare(b.hora_inicio ?? ''))

  useEffect(() => {
    const atualizarHoje = () => setHoje(new Date())
    const agora = new Date()
    const meiaNoite = new Date(agora.getFullYear(), agora.getMonth(), agora.getDate() + 1)
    const timer = setTimeout(atualizarHoje, meiaNoite.getTime() - agora.getTime())
    window.addEventListener('focus', atualizarHoje)
    return () => { clearTimeout(timer); window.removeEventListener('focus', atualizarHoje) }
  }, [chaveHoje])

  useEffect(() => {
    let ativo = true
    const controller = new AbortController()
    setCarregando(true); setErroCarga(''); setCompromissos([])
    const inicio = `${chaveMes}-01`
    const fim = chaveData(new Date(Number(chaveMes.slice(0, 4)), Number(chaveMes.slice(5, 7)), 0))
    listarCompromissos(inicio, fim, controller.signal).then(itens => {
      if (ativo) setCompromissos(itens)
    }).catch(error => {
      if (ativo) setErroCarga(error instanceof ApiError ? error.message : 'Não foi possível carregar a agenda.')
    }).finally(() => { if (ativo) setCarregando(false) })
    return () => { ativo = false; controller.abort() }
  }, [chaveMes, tentativa])

  useEffect(() => {
    if (!podeEscrever) return
    let ativo = true
    setCarregandoVinculos(true); setErroVinculos('')
    Promise.all([listClientsCompletos(), listProjectsCompletos()]).then(([listaClientes, listaProjetos]) => {
      if (ativo) { setClientes(listaClientes); setProjetos(listaProjetos) }
    }).catch(error => {
      if (ativo) setErroVinculos(error instanceof ApiError ? error.message : 'Não foi possível carregar clientes e projetos.')
    }).finally(() => { if (ativo) setCarregandoVinculos(false) })
    return () => { ativo = false }
  }, [podeEscrever, tentativaVinculos])

  function abrirFormulario(item: Compromisso | null = null) {
    if (!podeEscrever || !diaAberto || enviando.current || (!item && chaveData(diaAberto) < chaveData(new Date()))) return
    setEditando(item); setCliente(item?.cliente_id?.toString() ?? ''); setProjeto(item?.projeto_id?.toString() ?? '')
    setDiaInteiro(item?.dia_inteiro ?? false); setErro(''); setFormulario(true)
  }

  async function salvar(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!podeEscrever || enviando.current || carregandoVinculos || erroVinculos) return
    const dados = new FormData(event.currentTarget)
    if (!editando && String(dados.get('data')) < chaveData(new Date())) { setErro('Não é possível criar compromissos em datas passadas.'); return }
    const titulo = String(dados.get('titulo') ?? '').trim()
    const inicio = diaInteiro ? null : String(dados.get('inicio') ?? '')
    const fim = diaInteiro ? null : String(dados.get('fim') ?? '')
    if (!titulo) { setErro('Informe um título para o compromisso.'); return }
    if (!diaInteiro && (!inicio || !fim || fim <= inicio)) { setErro('O término deve ser depois do início.'); return }
    if (projeto && !projetos.some(item => item.id === Number(projeto) && item.cliente_id === Number(cliente))) { setErro('Selecione um projeto do cliente informado.'); return }
    const payload: CompromissoPayload = {
      titulo, data: String(dados.get('data')), hora_inicio: inicio, hora_fim: fim, dia_inteiro: diaInteiro,
      tipo: dados.get('tipo') as TipoCompromisso, cliente_id: cliente ? Number(cliente) : null, projeto_id: projeto ? Number(projeto) : null,
      observacoes: String(dados.get('observacoes') ?? '').trim() || null,
    }
    enviando.current = true; setSalvando(true); setErro('')
    try {
      const salvo = editando ? await atualizarCompromisso(editando.id, payload) : await criarCompromisso(payload)
      setCompromissos(atual => [...atual.filter(item => item.id !== salvo.id), salvo])
      const [ano, numeroMes, dia] = salvo.data.split('-').map(Number)
      setMes(new Date(ano, numeroMes - 1, 1)); setDiaAberto(new Date(ano, numeroMes - 1, dia))
      setFormulario(false); setAviso(editando ? 'Compromisso atualizado.' : 'Compromisso adicionado.')
    } catch (error) {
      setErro(error instanceof ApiError ? error.message : 'Não foi possível salvar o compromisso. Tente novamente.')
    } finally { enviando.current = false; setSalvando(false) }
  }

  async function confirmarRemocao() {
    if (!remover || !podeEscrever || enviando.current) return
    enviando.current = true; setSalvando(true); setErroRemocao('')
    try {
      await excluirCompromisso(remover.id)
      setCompromissos(atual => atual.filter(item => item.id !== remover.id))
      setRemover(null); setAviso('Compromisso removido.')
    } catch (error) {
      setErroRemocao(error instanceof ApiError ? error.message : 'Não foi possível remover o compromisso. Tente novamente.')
    } finally { enviando.current = false; setSalvando(false) }
  }

  return (
    <DashboardLayout title="Agenda" subtitle="Seu trabalho, um dia de cada vez." icon={<CalendarDays className="size-5" />}>
      <div className="mb-5 flex flex-wrap items-center justify-between gap-2 rounded-xl border border-primary/15 bg-primary/5 px-4 py-3 text-xs text-muted-foreground">
        <span>{podeEscrever ? 'Organize os compromissos da sua empresa.' : 'Agenda da empresa · Somente leitura.'}</span>
        <span role="status" className="text-primary">{aviso}</span>
      </div>

      <section className="rounded-2xl border border-border bg-card p-3 shadow-sm sm:p-5" aria-label={diaAberto ? 'Compromissos do dia' : 'Calendário mensal'}>
        <div className="mb-6 flex flex-wrap items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            {diaAberto && <IconButton aria-label="Voltar ao calendário" onClick={() => setDiaAberto(null)} variant="outline"><ArrowLeft className="size-4" /></IconButton>}
            <div>{!diaAberto && <p className="mb-1 text-[10px] font-semibold uppercase tracking-[0.18em] text-muted-foreground">Planejamento mensal</p>}
              {diaAberto ? <h2 className="text-xl font-semibold capitalize sm:text-2xl">{dataExtensa(diaAberto)}</h2> : <Popover>
                <PopoverTrigger asChild>
                  <button type="button" aria-label="Alterar mês e ano" className="group -ml-2 flex items-center gap-3 rounded-xl px-2 py-1.5 text-left transition-colors hover:bg-primary/5">
                    <h2 className="text-xl font-semibold capitalize sm:text-2xl">{mes.toLocaleDateString('pt-BR', { month: 'long', year: 'numeric' })}</h2>
                    <span className="flex size-8 items-center justify-center rounded-lg border border-primary/20 bg-primary/5 text-primary transition-colors group-hover:bg-primary/10"><CalendarDays className="size-4" /></span>
                    <span className="hidden text-xs font-medium text-primary sm:inline">Alterar mês e ano</span>
                  </button>
                </PopoverTrigger>
                <PopoverContent align="start" className="w-80 rounded-xl">
                  <p className="font-medium">Escolher mês e ano</p>
                  <p className="mt-1 text-xs text-muted-foreground">Selecione o período que deseja visualizar.</p>
                  <label className="mt-4 block text-sm font-medium">Ano<input aria-label="Ano do calendário" type="number" min={1900} max={2100} value={mes.getFullYear()} onChange={event => { const ano = Number(event.target.value); if (ano >= 1900 && ano <= 2100) setMes(new Date(ano, mes.getMonth(), 1)) }} className={campo} /></label>
                  <div className="mt-4 grid grid-cols-3 gap-2">{Array.from({ length: 12 }, (_, indice) => <button key={indice} type="button" aria-pressed={mes.getMonth() === indice} onClick={() => setMes(new Date(mes.getFullYear(), indice, 1))} className={`rounded-lg px-3 py-2 text-sm capitalize transition-colors ${mes.getMonth() === indice ? 'bg-primary text-primary-foreground' : 'bg-secondary/60 hover:bg-primary/10'}`}>{new Date(2000, indice, 1).toLocaleDateString('pt-BR', { month: 'short' })}</button>)}</div>
                </PopoverContent>
              </Popover>}
            </div>
          </div>
          {!diaAberto && <div className="flex items-center gap-2">
            <span className="mr-2 hidden text-sm text-muted-foreground sm:inline">{eventosMes.length} compromissos</span>
            <Button variant="outline" size="sm" onClick={() => setMes(new Date(hoje.getFullYear(), hoje.getMonth(), 1))}>Hoje</Button>
            <IconButton aria-label="Mês anterior" variant="outline" onClick={() => setMes(new Date(mes.getFullYear(), mes.getMonth() - 1, 1))}><ChevronLeft className="size-4" /></IconButton>
            <IconButton aria-label="Próximo mês" variant="outline" onClick={() => setMes(new Date(mes.getFullYear(), mes.getMonth() + 1, 1))}><ChevronRight className="size-4" /></IconButton>
          </div>}
        </div>

        {carregando ? <p role="status" className="py-10 text-center text-muted-foreground">Carregando agenda...</p> : erroCarga ? <div role="alert" className="py-8 text-center"><p className="mb-4 text-destructive">{erroCarga}</p><Button variant="outline" onClick={() => setTentativa(atual => atual + 1)}>Tentar novamente</Button></div> : !diaAberto ? <>
          <div className="overflow-x-auto pb-3">
            <div className="min-w-[700px]">
              <div className="grid grid-cols-7 gap-2">
                {diasCalendario(mes).map(data => {
                  const chave = chaveData(data)
                  const itens = compromissos.filter(item => item.data === chave).sort((a, b) => (a.hora_inicio ?? '').localeCompare(b.hora_inicio ?? ''))
                  const ehHoje = chave === chaveHoje
                  const ehPassado = chave < chaveHoje
                  return <button key={chave} type="button" onClick={() => setDiaAberto(data)} aria-label={`${dataExtensa(data)}, ${itens.length} compromissos`} aria-current={ehHoje ? 'date' : undefined} className={`${styles.dia} ${ehHoje ? styles.hoje : ''} ${ehPassado ? styles.passado : ''} group relative min-h-36 min-w-0 rounded-xl border border-border p-2.5 text-left xl:min-h-40`}>
                    <span className="mb-3 flex items-center justify-between"><span className={`flex size-7 items-center justify-center rounded-full text-sm font-medium ${ehHoje ? 'bg-primary text-primary-foreground' : ''}`}>{data.getDate()}</span><span className="mr-auto ml-2 text-[10px] capitalize text-muted-foreground">{data.toLocaleDateString('pt-BR', { weekday: 'short' })}</span>{podeEscrever && !ehPassado && <span className="text-primary opacity-0 transition-opacity group-hover:opacity-100 group-focus-visible:opacity-100"><Plus className="size-3.5" /></span>}</span>
                    <span className="block space-y-1.5">{itens.slice(0, 3).map(item => <span key={item.id} className={styles.evento} style={{ '--evento-cor': cores[item.tipo] } as CSSProperties}><span className="shrink-0 text-[10px] font-semibold tabular-nums">{item.hora_inicio?.slice(0, 5) || 'Dia todo'}</span><span className="truncate">{item.titulo}</span></span>)}</span>
                    {itens.length > 3 && <span className="mt-2 block pl-1 text-[10px] font-medium text-muted-foreground">+{itens.length - 3} compromisso{itens.length - 3 > 1 ? 's' : ''}</span>}
                  </button>
                })}
              </div>
            </div>
          </div>
          <div className="mt-4 flex flex-wrap items-center justify-between gap-3 border-t border-border pt-4 text-xs text-muted-foreground"><span>Clique em um dia para ver ou adicionar compromissos.</span><div className="flex flex-wrap gap-4">{Object.entries(tiposCompromisso).map(([tipo, nome]) => <span key={tipo} className="flex items-center gap-1.5"><span className="size-2 rounded-full" style={{ background: cores[tipo as TipoCompromisso] }} />{nome}</span>)}</div></div>
        </> : <div className="space-y-4">
          {diaPassado && <p className="text-sm text-muted-foreground">Dia anterior: consulta e edição disponíveis. Novos compromissos somente a partir de hoje.</p>}
          {eventosDia.length === 0 && <div className="rounded-xl border border-dashed border-border px-5 py-14 text-center"><CalendarDays className="mx-auto mb-4 size-8 text-primary/60" /><h3 className="font-medium">Um dia cheio de possibilidades</h3><p className="mb-5 mt-2 text-sm text-muted-foreground">Nenhum compromisso por aqui. Reserve espaço para seu próximo trabalho.</p>{podeCriarNoDia && <Button onClick={() => abrirFormulario()} size="sm">Adicionar compromisso</Button>}</div>}
          {eventosDia.map(item => <article key={item.id} className="flex gap-3 rounded-xl border border-border p-4 sm:gap-6 sm:p-5">
            <div className="w-16 shrink-0 text-sm font-semibold tabular-nums">{item.hora_inicio?.slice(0, 5) || 'Dia inteiro'}{item.hora_fim && <span className="mt-1 block text-xs font-normal text-muted-foreground">até {item.hora_fim.slice(0, 5)}</span>}</div>
            <div className="w-1 shrink-0 rounded-full" style={{ background: cores[item.tipo] }} />
            <div className="min-w-0 flex-1"><span className="text-xs font-medium" style={{ color: cores[item.tipo] }}>{tiposCompromisso[item.tipo]}</span><h3 className="mt-1 break-words font-semibold">{item.titulo}</h3><div className="mt-3 flex flex-wrap gap-x-5 gap-y-2 text-xs text-muted-foreground">{item.cliente_nome && <span className="flex items-center gap-1.5"><Users className="size-3.5" />{item.cliente_nome}</span>}{item.projeto_nome && <span className="flex items-center gap-1.5"><Folder className="size-3.5" />{item.projeto_nome}</span>}</div>{item.observacoes && <p className="mt-3 whitespace-pre-wrap break-words text-sm text-muted-foreground">{item.observacoes}</p>}</div>
            {podeEscrever && <div className="flex flex-wrap items-start gap-2"><Button variant="outline" size="sm" onClick={() => abrirFormulario(item)}>Editar</Button><IconButton aria-label={`Remover ${item.titulo}`} className="self-start" onClick={() => { setErroRemocao(''); setRemover(item) }}><Trash2 className="size-4" /></IconButton></div>}
          </article>)}
          {podeCriarNoDia && eventosDia.length > 0 && <button className="flex w-full items-center justify-center gap-2 rounded-xl border border-dashed border-primary/30 py-4 text-sm font-medium text-primary hover:bg-primary/5" onClick={() => abrirFormulario()}><Plus className="size-4" />Adicionar compromisso neste dia</button>}
        </div>}
      </section>

      <Dialog open={formulario && podeEscrever} onOpenChange={aberto => { if (!enviando.current) setFormulario(aberto) }}><DialogContent className="max-h-[90dvh] overflow-y-auto sm:max-w-lg"><DialogHeader><DialogTitle>{editando ? 'Editar compromisso' : 'Novo compromisso'}</DialogTitle><DialogDescription>Reserve um horário. Cliente e projeto são opcionais.</DialogDescription></DialogHeader>
        <form key={editando?.id ?? 'novo'} onSubmit={salvar} className="space-y-4">
          <fieldset disabled={salvando} className="space-y-4">
          {carregandoVinculos && <p role="status" className="text-sm text-muted-foreground">Carregando clientes e projetos...</p>}
          {erroVinculos && <div role="alert"><p className="mb-2 text-sm text-destructive">{erroVinculos}</p><Button type="button" variant="outline" onClick={() => setTentativaVinculos(atual => atual + 1)}>Tentar novamente</Button></div>}
          <label className="block text-sm font-medium">Título<input name="titulo" defaultValue={editando?.titulo ?? ''} required maxLength={120} autoFocus placeholder="Ex.: Apresentação da identidade visual" className={campo} /></label>
          <div className="grid grid-cols-2 gap-4"><label className="text-sm font-medium">Data<input type="date" name="data" required min={editando ? undefined : chaveHoje} defaultValue={editando?.data ?? chaveData(diaAberto ?? hoje)} className={campo} /></label><label className="text-sm font-medium">Tipo<select name="tipo" defaultValue={editando?.tipo ?? 'geral'} className={campo}>{Object.entries(tiposCompromisso).map(([tipo, nome]) => <option key={tipo} value={tipo}>{nome}</option>)}</select></label></div>
          <label className="flex items-center gap-2 text-sm"><input type="checkbox" checked={diaInteiro} onChange={e => setDiaInteiro(e.target.checked)} className="accent-primary" />Dia inteiro</label>
          {!diaInteiro && <div className="grid grid-cols-2 gap-4"><label className="text-sm font-medium">Início<input type="time" name="inicio" required defaultValue={editando?.hora_inicio?.slice(0, 5) ?? '09:00'} className={campo} /></label><label className="text-sm font-medium">Término<input type="time" name="fim" required defaultValue={editando?.hora_fim?.slice(0, 5) ?? '10:00'} className={campo} /></label></div>}
          <label className="block text-sm font-medium">Cliente<select value={cliente} disabled={carregandoVinculos || !!erroVinculos} onChange={e => { setCliente(e.target.value); setProjeto('') }} className={campo}><option value="">Sem vínculo</option>{clientes.map(item => <option key={item.id} value={item.id}>{item.nome_empresa || item.nome}</option>)}</select></label>
          <label className="block text-sm font-medium">Projeto<select value={projeto} disabled={!cliente || carregandoVinculos || !!erroVinculos} onChange={e => setProjeto(e.target.value)} className={campo}><option value="">Sem projeto</option>{projetos.filter(item => item.cliente_id === Number(cliente)).map(item => <option key={item.id} value={item.id}>{item.nome}</option>)}</select></label>
          <label className="block text-sm font-medium">Observações<textarea name="observacoes" defaultValue={editando?.observacoes ?? ''} maxLength={2000} rows={3} placeholder="Detalhes que vale lembrar…" className={`${campo} resize-y`} /></label>
          {erro && <p role="alert" className="text-sm text-destructive">{erro}</p>}
          <div className="flex justify-end gap-2 border-t border-border pt-4"><Button type="button" variant="outline" onClick={() => setFormulario(false)}>Cancelar</Button><Button type="submit" disabled={salvando || carregandoVinculos || !!erroVinculos} leadingIcon={<Clock3 className="size-4" />}>{salvando ? 'Salvando...' : editando ? 'Salvar alterações' : 'Adicionar compromisso'}</Button></div>
          </fieldset>
        </form>
      </DialogContent></Dialog>
      <Dialog open={!!remover && podeEscrever} onOpenChange={aberto => { if (!aberto && !enviando.current) setRemover(null) }}><DialogContent><DialogHeader><DialogTitle>Remover compromisso?</DialogTitle><DialogDescription>“{remover?.titulo}” será removido da agenda. Esta ação não pode ser desfeita.</DialogDescription></DialogHeader>{erroRemocao && <p role="alert" className="text-sm text-destructive">{erroRemocao}</p>}<div className="flex justify-end gap-2"><Button variant="outline" disabled={salvando} onClick={() => setRemover(null)}>Cancelar</Button><Button variant="destructive" disabled={salvando} onClick={() => void confirmarRemocao()}>{salvando ? 'Removendo...' : 'Remover compromisso'}</Button></div></DialogContent></Dialog>
    </DashboardLayout>
  )
}
