'use client'

import { ValidatedForm } from './validated-form'

import { LoadingState } from '@/components/dashboard/ui-states'

import { useEffect, useState } from 'react'
import { useRouter } from 'next/navigation'

import { ApiError } from '@/lib/api'
import { Categoria, listarCategoriasCompletos } from '@/lib/categories'
import { addMonthsToIsoDate, formatDateBr } from '@/lib/dates'
import {
  Expense,
  ExpenseCreatePayload,
  ExpenseStatus,
  ExpenseUpdatePayload,
  createExpense,
  expenseStatusOptions,
  getExpense,
  updateExpense,
} from '@/lib/expenses'
import { currencyToNumber, formatCurrency, maskCurrency } from '@/lib/masks'
import { Project, listProjectsCompletos } from '@/lib/projects'
import { Button } from './buttons'
import { Input, Select } from './form-elements'
import { FormActions, FormSection } from './page-components'

type ValoresFormularioDespesa = {
  descricao: string
  projectId: string
  categoryId: string
  valor: string
  dueDate: string
  status: ExpenseStatus
  isInstallment: boolean
  installmentCount: string
}

const emptyForm: ValoresFormularioDespesa = {
  descricao: '',
  projectId: '',
  categoryId: '',
  valor: formatCurrency(0),
  dueDate: '',
  status: 'pendente',
  isInstallment: false,
  installmentCount: '2',
}

function despesaParaFormulario(expense: Expense): ValoresFormularioDespesa {
  return {
    descricao: expense.descricao,
    projectId: String(expense.projeto_id),
    categoryId: String(expense.categoria_id),
    valor: formatCurrency(expense.valor),
    dueDate: expense.data_vencimento,
    status: expense.status,
    isInstallment: expense.quantidade_parcelas > 1,
    installmentCount: String(expense.quantidade_parcelas),
  }
}

function validarDespesa(form: ValoresFormularioDespesa): Record<string, string> {
  const errors: Record<string, string> = {}
  if (form.descricao.trim().length < 2) errors.descricao = 'Informe a descrição da despesa.'
  if (!form.projectId) errors.projectId = 'Selecione um projeto.'
  if (!form.categoryId) errors.categoryId = 'Selecione uma categoria.'
  if (currencyToNumber(form.valor) <= 0) errors.valor = 'Informe um valor maior que zero.'
  if (!form.dueDate) errors.dueDate = 'Informe a data do primeiro vencimento.'
  const installments = Number(form.installmentCount)
  if (form.isInstallment && (!Number.isInteger(installments) || installments < 2 || installments > 60)) {
    errors.installmentCount = 'Informe entre 2 e 60 parcelas.'
  }
  return errors
}

interface PropriedadesFormularioDespesa {
  idDespesa?: number
}

export function FormularioDespesa({ idDespesa }: PropriedadesFormularioDespesa) {
  const router = useRouter()
  const [form, setForm] = useState<ValoresFormularioDespesa>(emptyForm)
  const [projects, setProjects] = useState<Project[]>([])
  const [categories, setCategories] = useState<Categoria[]>([])
  const [expense, setExpense] = useState<Expense | null>(null)
  const [errors, setErrors] = useState<Record<string, string>>({})
  const [feedback, setFeedback] = useState<string | null>(null)
  const [isLoading, setIsLoading] = useState(true)
  const [isSaving, setIsSaving] = useState(false)
  const [erroCarregamento, setErroCarregamento] = useState<string | null>(null)
  const [tentativa, setTentativa] = useState(0)

  useEffect(() => {
    let atual = true
    async function loadData() {
      setIsLoading(true)
      setErroCarregamento(null)
      try {
        const [availableProjects, availableCategories, currentExpense] = await Promise.all([
          listProjectsCompletos('', 'todos'),
          listarCategoriasCompletos('', 'despesa', 'ativo'),
          idDespesa ? getExpense(idDespesa) : Promise.resolve(null),
        ])
        if (!atual) return
        setProjects(availableProjects)
        setCategories(availableCategories)
        if (currentExpense) {
          setExpense(currentExpense)
          setForm(despesaParaFormulario(currentExpense))
        }
      } catch (error) {
        if (atual) setErroCarregamento(error instanceof ApiError ? error.message : 'Não foi possível carregar os dados da despesa.')
      } finally {
        if (atual) setIsLoading(false)
      }
    }
    void loadData()
    return () => { atual = false }
  }, [idDespesa, tentativa])

  const updateField = <K extends keyof ValoresFormularioDespesa>(field: K, value: ValoresFormularioDespesa[K]) => {
    setForm((current) => ({ ...current, [field]: value }))
    setErrors((current) => ({ ...current, [field]: '' }))
    setFeedback(null)
  }

  const installmentCount = form.isInstallment ? Number(form.installmentCount) || 0 : 1
  const totalAmount = currencyToNumber(form.valor)
  const approximateInstallmentAmount = installmentCount > 0 ? totalAmount / installmentCount : 0
  const finalDueDate = form.dueDate && installmentCount > 0
    ? addMonthsToIsoDate(form.dueDate, installmentCount - 1)
    : ''

  const categoriaAtualInativa = expense && !categories.some((categoria) => categoria.id === expense.categoria_id)
  const categoriaSelecionadaAtiva = categories.some((categoria) => String(categoria.id) === form.categoryId)

  const handleSubmit = async () => {
    const validationErrors = validarDespesa(form)
    if (!categoriaSelecionadaAtiva) validationErrors.categoryId = 'Selecione uma categoria ativa de despesa.'
    setErrors(validationErrors)
    setFeedback(null)
    if (Object.keys(validationErrors).length > 0) {
      setFeedback('Revise os campos obrigatórios destacados.')
      return
    }

    setIsSaving(true)
    try {
      if (idDespesa) {
        const payload: ExpenseUpdatePayload = {
          projeto_id: Number(form.projectId),
          categoria_id: Number(form.categoryId),
          valor: currencyToNumber(form.valor),
          data_vencimento: form.dueDate,
          status: form.status,
          descricao: form.descricao.trim(),
        }
        await updateExpense(idDespesa, payload)
      } else {
        const payload: ExpenseCreatePayload = {
          projeto_id: Number(form.projectId),
          categoria_id: Number(form.categoryId),
          valor_total: totalAmount,
          data_vencimento: form.dueDate,
          quantidade_parcelas: installmentCount,
          status: form.status,
          descricao: form.descricao.trim(),
        }
        await createExpense(payload)
      }
      router.push('/dashboard/despesas')
    } catch (error) {
      setFeedback(
        error instanceof ApiError
          ? error.message
          : `Não foi possível ${idDespesa ? 'atualizar' : 'registrar'} a despesa.`,
      )
      setIsSaving(false)
    }
  }

  if (isLoading) {
    return <LoadingState message="Carregando dados da despesa..." />
  }

  if (erroCarregamento) {
    return (
      <div role="alert" className="max-w-3xl rounded-xl border border-destructive/30 bg-destructive/10 p-6">
        <p className="text-sm text-destructive">{erroCarregamento}</p>
        <Button className="mt-4" onClick={() => setTentativa((atual) => atual + 1)}>Tentar novamente</Button>
      </div>
    )
  }

  if (projects.length === 0) {
    return (
      <div className="max-w-3xl rounded-xl border border-warning/30 bg-warning/10 p-6">
        <h3 className="font-semibold text-foreground">Cadastre um projeto primeiro</h3>
        <p className="mt-1 text-sm text-muted-foreground">
          Toda despesa precisa estar vinculada a um projeto.
        </p>
        <Button className="mt-4" onClick={() => router.push('/dashboard/projetos/novo')}>
          Cadastrar projeto
        </Button>
      </div>
    )
  }

  if (categories.length === 0) {
    return (
      <div className="max-w-3xl rounded-xl border border-warning/30 bg-warning/10 p-6">
        <h3 className="font-semibold text-foreground">Cadastre uma categoria de despesa primeiro</h3>
        {categoriaAtualInativa && <p className="mt-2 text-sm">Categoria atual: {expense.categoria_nome} (inativa).</p>}
        <p className="mt-1 text-sm text-muted-foreground">
          Toda despesa precisa de uma categoria ativa para compor os relatórios financeiros.
        </p>
        <Button className="mt-4" onClick={() => router.push('/dashboard/categorias')}>
          Cadastrar categoria
        </Button>
      </div>
    )
  }

  return (
    <ValidatedForm className="max-w-3xl" onSubmit={() => void handleSubmit()}>
      <FormSection title="Informações da despesa" descricao="Vincule a saída ao projeto correspondente.">
        <Input
          id="expense-descricao"
          label="Descrição"
          placeholder="Ex: Assinatura de ferramenta"
          value={form.descricao}
          onChange={(event) => updateField('descricao', event.target.value)}
          error={errors.descricao}
          required
        />
        <Select
          id="expense-project"
          label="Projeto"
          value={form.projectId}
          onChange={(event) => updateField('projectId', event.target.value)}
          error={errors.projectId}
          options={[
            { value: '', label: 'Selecione um projeto' },
            ...projects.map((project) => ({
              value: String(project.id),
              label: `${project.nome} - ${project.cliente_nome}`,
            })),
          ]}
          required
        />
        <Select
          id="expense-category"
          label="Categoria"
          value={form.categoryId}
          onChange={(event) => updateField('categoryId', event.target.value)}
          error={errors.categoryId}
          options={[
            { value: '', label: 'Selecione uma categoria' },
            ...(categoriaAtualInativa ? [{ value: String(expense.categoria_id), label: `${expense.categoria_nome} (inativa)` }] : []),
            ...categories.map((category) => ({
              value: String(category.id),
              label: category.nome,
            })),
          ]}
          required
        />
        {categoriaAtualInativa && !categoriaSelecionadaAtiva && (
          <p role="status" className="text-sm text-warning">A categoria atual está inativa. Selecione uma categoria ativa de despesa para salvar.</p>
        )}
      </FormSection>

      <div className="mt-6">
        <FormSection
          title={idDespesa ? 'Dados da parcela' : 'Valor e parcelamento'}
          descricao={idDespesa ? 'A alteração afeta somente esta parcela.' : 'Informe o valor total da despesa.'}
        >
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <Input
              id="expense-valor"
              label={idDespesa ? 'Valor da parcela' : 'Valor total'}
              placeholder="R$ 0,00"
              value={form.valor}
              onChange={(event) => updateField('valor', maskCurrency(event.target.value))}
              error={errors.valor}
              inputMode="numeric"
              required
            />
            <Input
              id="expense-due-date"
              label={idDespesa ? 'Vencimento' : 'Primeiro vencimento'}
              type="date"
              value={form.dueDate}
              onChange={(event) => updateField('dueDate', event.target.value)}
              error={errors.dueDate}
              required
            />
          </div>

          {!idDespesa && (
            <>
              <label className="flex cursor-pointer items-center gap-3 rounded-lg border border-border bg-secondary/30 p-4">
                <input
                  type="checkbox"
                  checked={form.isInstallment}
                  onChange={(event) => updateField('isInstallment', event.target.checked)}
                  className="h-4 w-4 rounded border-border accent-primary"
                />
                <span>
                  <span className="block text-sm font-medium text-foreground">Parcelar esta despesa</span>
                  <span className="block text-xs text-muted-foreground">Gera um vencimento por mês.</span>
                </span>
              </label>

              {form.isInstallment && (
                <Input
                  id="expense-installments"
                  label="Quantidade de parcelas (meses)"
                  type="number"
                  min={2}
                  max={60}
                  value={form.installmentCount}
                  onChange={(event) => updateField('installmentCount', event.target.value)}
                  error={errors.installmentCount}
                  required
                />
              )}

              {form.isInstallment && totalAmount > 0 && form.dueDate && installmentCount >= 2 && (
                <div role="status" className="rounded-lg border border-primary/20 bg-primary/10 px-4 py-3 text-sm">
                  <p className="font-medium text-foreground">
                    {installmentCount} parcelas de aproximadamente {formatCurrency(approximateInstallmentAmount)}
                  </p>
                  <p className="mt-1 text-muted-foreground">
                    Primeiro vencimento em {formatDateBr(form.dueDate)} e último em {formatDateBr(finalDueDate)}.
                  </p>
                </div>
              )}
            </>
          )}

          {expense && expense.quantidade_parcelas > 1 && (
            <div className="rounded-lg border border-border bg-secondary/30 px-4 py-3 text-sm text-muted-foreground">
              Parcela {expense.numero_parcela}/{expense.quantidade_parcelas}. Valor total original: {formatCurrency(expense.valor_total)}.
            </div>
          )}

          <Select
            id="expense-status"
            label="Status"
            value={form.status}
            onChange={(event) => updateField('status', event.target.value as ExpenseStatus)}
            options={expenseStatusOptions}
            required
          />
        </FormSection>
      </div>

      {feedback && (
        <div role="alert" className="mt-4 rounded-lg border border-destructive/30 bg-destructive/10 px-4 py-3 text-sm text-destructive">
          {feedback}
        </div>
      )}

      <FormActions
        onCancel={() => router.push('/dashboard/despesas')}
        submitLabel={idDespesa ? 'Salvar alterações' : 'Registrar despesa'}
        submitKind={idDespesa ? 'save' : 'create'}
        isLoading={isSaving}
      />
    </ValidatedForm>
  )
}
