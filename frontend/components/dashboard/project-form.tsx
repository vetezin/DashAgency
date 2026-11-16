'use client'

import { useEffect, useState } from 'react'
import { useRouter } from 'next/navigation'

import { ValidatedForm } from './validated-form'
import { LoadingState } from '@/components/dashboard/ui-states'

import { ApiError } from '@/lib/api'
import { Client, listClientsCompletos } from '@/lib/clients'
import { currencyToNumber, formatCurrency, maskCurrency } from '@/lib/masks'
import {
  Project,
  ProjectPayload,
  ProjectStatus,
  createProject,
  getProject,
  projectStatusOptions,
  updateProject,
  updateProjectStatus,
} from '@/lib/projects'
import { Button } from './buttons'
import { Input, Select, Textarea } from './form-elements'
import { FormActions, FormSection } from './page-components'

type ProjectFormValues = {
  nome: string
  clientId: string
  expectedRevenue: string
  expectedCost: string
  status: ProjectStatus
  descricao: string
}

const emptyForm: ProjectFormValues = {
  nome: '',
  clientId: '',
  expectedRevenue: formatCurrency(0),
  expectedCost: formatCurrency(0),
  status: 'planejado',
  descricao: '',
}

function projectToForm(project: Project): ProjectFormValues {
  return {
    nome: project.nome,
    clientId: String(project.cliente_id),
    expectedRevenue: formatCurrency(project.receita_prevista),
    expectedCost: formatCurrency(project.custo_previsto),
    status: project.status,
    descricao: project.descricao ?? '',
  }
}

function validateProject(form: ProjectFormValues): Record<string, string> {
  const errors: Record<string, string> = {}
  if (form.nome.trim().length < 2) errors.nome = 'Informe o nome do projeto.'
  if (!form.clientId) errors.clientId = 'Selecione um cliente.'
  if (currencyToNumber(form.expectedRevenue) < 0) errors.expectedRevenue = 'A receita não pode ser negativa.'
  if (currencyToNumber(form.expectedCost) < 0) errors.expectedCost = 'O custo não pode ser negativo.'
  return errors
}

interface ProjectFormProps {
  projectId?: number
}

export function ProjectForm({ projectId }: ProjectFormProps) {
  const router = useRouter()
  const [form, setForm] = useState<ProjectFormValues>(emptyForm)
  const [project, setProject] = useState<Project | null>(null)
  const [motivo, setMotivo] = useState('')
  const [clients, setClients] = useState<Client[]>([])
  const [errors, setErrors] = useState<Record<string, string>>({})
  const [feedback, setFeedback] = useState<string | null>(null)
  const [isLoading, setIsLoading] = useState(true)
  const [isSaving, setIsSaving] = useState(false)

  useEffect(() => {
    async function loadData() {
      try {
        const [availableClients, project] = await Promise.all([
          listClientsCompletos('', 'todos'),
          projectId ? getProject(projectId) : Promise.resolve(null),
        ])
        setClients(availableClients)
        if (project) { setProject(project); setForm(projectToForm(project)) }
      } catch (error) {
        setFeedback(error instanceof ApiError ? error.message : 'Não foi possível carregar os dados do projeto.')
      } finally {
        setIsLoading(false)
      }
    }

    void loadData()
  }, [projectId])

  const updateField = <K extends keyof ProjectFormValues>(field: K, value: ProjectFormValues[K]) => {
    setForm((current) => ({ ...current, [field]: value }))
    setErrors((current) => ({ ...current, [field]: '' }))
    setFeedback(null)
  }

  const handleSubmit = async () => {
    if (isSaving) return
    const validationErrors = validateProject(form)
    if (form.status === 'cancelado' && project?.status !== 'cancelado' && motivo.trim().length < 50) validationErrors.motivo = 'Informe um motivo com pelo menos 50 caracteres.'
    setErrors(validationErrors)
    setFeedback(null)
    if (Object.keys(validationErrors).length > 0) {
      setFeedback('Revise os campos obrigatórios destacados.')
      return
    }

    const payload: ProjectPayload = {
      cliente_id: Number(form.clientId),
      nome: form.nome.trim(),
      receita_prevista: currencyToNumber(form.expectedRevenue),
      custo_previsto: currencyToNumber(form.expectedCost),
      status: form.status,
      descricao: form.descricao.trim() || null,
    }

    setIsSaving(true)
    try {
      if (projectId) {
        await updateProject(projectId, { ...payload, status: project?.status ?? payload.status, motivo_cancelamento: project?.motivo_cancelamento })
        if (project && form.status !== project.status) await updateProjectStatus(projectId, form.status, motivo)
      } else {
        await createProject(payload)
      }
      router.push('/dashboard/projetos')
    } catch (error) {
      setFeedback(
        error instanceof ApiError
          ? error.message
          : `Não foi possível ${projectId ? 'atualizar' : 'cadastrar'} o projeto.`,
      )
      setIsSaving(false)
    }
  }

  if (isLoading) {
    return <LoadingState message="Carregando dados do projeto..." />
  }

  if (clients.length === 0) {
    return (
      <div className="max-w-3xl rounded-xl border border-warning/30 bg-warning/10 p-6">
        <h3 className="font-semibold text-foreground">Cadastre um cliente primeiro</h3>
        <p className="mt-1 text-sm text-muted-foreground">
          Todo projeto precisa estar vinculado a um cliente da empresa.
        </p>
        <Button className="mt-4" onClick={() => router.push('/dashboard/clientes/novo')}>
          Cadastrar cliente
        </Button>
      </div>
    )
  }

  return (
    <ValidatedForm className="max-w-3xl" onSubmit={() => void handleSubmit()}>
      <FormSection title="Dados do projeto" descricao="Campos com asterisco são obrigatórios.">
        <Input
          id="project-nome"
          label="Nome do projeto"
          placeholder="Ex: Campanha de lançamento"
          value={form.nome}
          onChange={(event) => updateField('nome', event.target.value)}
          error={errors.nome}
          required
        />
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <Select
            id="project-client"
            disabled={Boolean(project?.orcamento_id) || isSaving}
            label="Cliente"
            value={form.clientId}
            onChange={(event) => updateField('clientId', event.target.value)}
            error={errors.clientId}
            options={[
              { value: '', label: 'Selecione um cliente' },
              ...clients.map((client) => ({
                value: String(client.id),
                label: `${client.nome} - ${client.nome_empresa}${client.ativo ? '' : ' (inativo)'}`,
              })),
            ]}
            required
          />
          <Select
            id="project-status"
            label="Status"
            value={form.status}
            onChange={(event) => updateField('status', event.target.value as ProjectStatus)}
            disabled={!projectId || project?.status === 'cancelado' || isSaving}
            options={projectStatusOptions}
            required
          />
        </div>
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <Input
            id="project-revenue"
            label="Receita esperada"
            placeholder="R$ 0,00"
            value={form.expectedRevenue}
            onChange={(event) => updateField('expectedRevenue', maskCurrency(event.target.value))}
            error={errors.expectedRevenue}
            inputMode="numeric"
            required
          />
          <Input
            id="project-cost"
            label="Custo esperado"
            placeholder="R$ 0,00"
            value={form.expectedCost}
            onChange={(event) => updateField('expectedCost', maskCurrency(event.target.value))}
            error={errors.expectedCost}
            inputMode="numeric"
            required
          />
        </div>
        {form.status === 'cancelado' && <Textarea id="project-motivo" label="Motivo do cancelamento" value={project?.status === 'cancelado' ? project.motivo_cancelamento ?? '' : motivo} readOnly={project?.status === 'cancelado'} onChange={event => setMotivo(event.target.value)} error={errors.motivo} minLength={50} required />}
        <Textarea
          id="project-descricao"
          label="Descrição"
          placeholder="Descreva os objetivos e o escopo do projeto..."
          value={form.descricao}
          onChange={(event) => updateField('descricao', event.target.value)}
          maxLength={2000}
          rows={4}
        />
      </FormSection>

      {feedback && (
        <div role="alert" className="mt-4 rounded-lg border border-destructive/30 bg-destructive/10 px-4 py-3 text-sm text-destructive">
          {feedback}
        </div>
      )}

      <FormActions
        onCancel={() => router.push('/dashboard/projetos')}
        submitLabel={projectId ? 'Salvar alterações' : 'Cadastrar projeto'}
        submitKind={projectId ? 'save' : 'create'}
        isLoading={isSaving}
      />
    </ValidatedForm>
  )
}
