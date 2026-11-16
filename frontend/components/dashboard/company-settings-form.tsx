'use client'

import { ValidatedForm } from './validated-form'

import { LoadingState } from '@/components/dashboard/ui-states'

import { useEffect, useState } from 'react'
import { useRouter } from 'next/navigation'
import { Save, Trash2 } from 'lucide-react'

import { ApiError, apiRequest } from '@/lib/api'
import { maskCnpj, maskPhone, normalizeEmail, normalizeWebsite } from '@/lib/masks'
import { isValidCnpj, isValidEmail, isValidPhone, isValidWebsite } from '@/lib/validators'
import { Button } from './buttons'
import { Input, Select, Textarea } from './form-elements'

type Company = {
  id: number
  nome: string
  status: string
  cnpj: string | null
  email: string | null
  telefone: string | null
  endereco: string | null
  site: string | null
  fuso_horario: string
}

type CompanyForm = {
  nome: string
  cnpj: string
  email: string
  telefone: string
  endereco: string
  site: string
  fuso_horario: string
}

const emptyForm: CompanyForm = {
  nome: '',
  cnpj: '',
  email: '',
  telefone: '',
  endereco: '',
  site: '',
  fuso_horario: 'America/Sao_Paulo',
}

const timezoneOptions = [
  { value: 'America/Sao_Paulo', label: 'Brasília (GMT-3)' },
  { value: 'America/Recife', label: 'Recife (GMT-3)' },
  { value: 'America/Fortaleza', label: 'Fortaleza (GMT-3)' },
  { value: 'America/Manaus', label: 'Manaus (GMT-4)' },
  { value: 'America/Cuiaba', label: 'Cuiabá (GMT-4)' },
  { value: 'America/Rio_Branco', label: 'Rio Branco (GMT-5)' },
]

function validateCompany(form: CompanyForm): Record<string, string> {
  const errors: Record<string, string> = {}

  if (form.nome.trim().length < 2) {
    errors.nome = 'Informe o nome da empresa.'
  }
  if (!form.cnpj.trim()) {
    errors.cnpj = 'Informe o CNPJ.'
  } else if (!isValidCnpj(form.cnpj)) {
    errors.cnpj = 'Informe um CNPJ válido.'
  }
  if (!form.email.trim()) {
    errors.email = 'Informe o e-mail da empresa.'
  } else if (!isValidEmail(form.email)) {
    errors.email = 'Informe um e-mail válido.'
  }
  if (!form.telefone.trim()) {
    errors.telefone = 'Informe o telefone.'
  } else if (!isValidPhone(form.telefone)) {
    errors.telefone = 'Informe o telefone com DDD.'
  }
  if (form.endereco.trim().length < 5) {
    errors.endereco = 'Informe o endereço completo.'
  }
  if (form.site && !isValidWebsite(normalizeWebsite(form.site))) {
    errors.site = 'Informe um site válido.'
  }
  if (!form.fuso_horario) {
    errors.fuso_horario = 'Selecione o fuso horário.'
  }

  return errors
}

function companyToForm(empresa: Company): CompanyForm {
  return {
    nome: empresa.nome,
    cnpj: maskCnpj(empresa.cnpj ?? ''),
    email: empresa.email ?? '',
    telefone: maskPhone(empresa.telefone ?? ''),
    endereco: empresa.endereco ?? '',
    site: empresa.site ?? '',
    fuso_horario: empresa.fuso_horario || 'America/Sao_Paulo',
  }
}

export function CompanySettingsForm() {
  const router = useRouter()
  const [form, setForm] = useState<CompanyForm>(emptyForm)
  const [errors, setErrors] = useState<Record<string, string>>({})
  const [isLoading, setIsLoading] = useState(true)
  const [isSaving, setIsSaving] = useState(false)
  const [isDeactivating, setIsDeactivating] = useState(false)
  const [showDeactivationConfirmation, setShowDeactivationConfirmation] = useState(false)
  const [feedback, setFeedback] = useState<{ type: 'success' | 'error'; message: string } | null>(null)

  useEffect(() => {
    async function loadCompany() {
      try {
        const empresa = await apiRequest<Company>('/empresas/atual')
        setForm(companyToForm(empresa))
      } catch (error) {
        const message = error instanceof ApiError ? error.message : 'Não foi possível carregar os dados da empresa.'
        setFeedback({ type: 'error', message })
      } finally {
        setIsLoading(false)
      }
    }

    void loadCompany()
  }, [])

  const updateField = (field: keyof CompanyForm, value: string) => {
    setForm((current) => ({ ...current, [field]: value }))
    setErrors((current) => ({ ...current, [field]: '' }))
    setFeedback(null)
  }

  const handleSubmit = async () => {
    const validationErrors = validateCompany(form)
    setErrors(validationErrors)
    setFeedback(null)

    if (Object.keys(validationErrors).length > 0) {
      setFeedback({ type: 'error', message: 'Revise os campos obrigatórios destacados.' })
      return
    }

    setIsSaving(true)
    try {
      const empresa = await apiRequest<Company>('/empresas/atual', {
        method: 'PUT',
        body: JSON.stringify({
          ...form,
          email: normalizeEmail(form.email),
          site: normalizeWebsite(form.site) || null,
        }),
      })
      setForm(companyToForm(empresa))
      setFeedback({ type: 'success', message: 'Dados da empresa atualizados com sucesso.' })
    } catch (error) {
      const message = error instanceof ApiError ? error.message : 'Não foi possível salvar os dados da empresa.'
      setFeedback({ type: 'error', message })
    } finally {
      setIsSaving(false)
    }
  }

  const handleDeactivate = async () => {
    setIsDeactivating(true)
    setFeedback(null)

    try {
      await apiRequest<void>('/empresas/atual', { method: 'DELETE' })
      localStorage.removeItem('auth_token')
      localStorage.removeItem('auth_user')
      router.replace('/login')
    } catch (error) {
      const message = error instanceof ApiError ? error.message : 'Não foi possível desativar a empresa.'
      setFeedback({ type: 'error', message })
      setShowDeactivationConfirmation(false)
      setIsDeactivating(false)
    }
  }

  if (isLoading) {
    return <LoadingState message="Carregando dados da empresa..." />
  }

  return (
    <div className="space-y-8">
      <ValidatedForm className="space-y-4" onSubmit={() => void handleSubmit()}>
        <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
          <Input
            id="empresa-nome"
            label="Nome da empresa"
            value={form.nome}
            onChange={(event) => updateField('nome', event.target.value)}
            error={errors.nome}
            required
          />
          <Input
            id="empresa-cnpj"
            label="CNPJ"
            placeholder="00.000.000/0001-00"
            value={form.cnpj}
            onChange={(event) => updateField('cnpj', maskCnpj(event.target.value))}
            error={errors.cnpj}
            inputMode="numeric"
            required
          />
        </div>

        <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
          <Input
            id="empresa-email"
            label="E-mail"
            type="email"
            placeholder="contato@empresa.com"
            value={form.email}
            onChange={(event) => updateField('email', normalizeEmail(event.target.value))}
            error={errors.email}
            required
          />
          <Input
            id="empresa-telefone"
            label="Telefone"
            placeholder="(11) 99999-9999"
            value={form.telefone}
            onChange={(event) => updateField('telefone', maskPhone(event.target.value))}
            error={errors.telefone}
            inputMode="tel"
            required
          />
        </div>

        <Textarea
          id="empresa-endereco"
          label="Endereço"
          placeholder="Rua, número, bairro, cidade - UF"
          rows={3}
          value={form.endereco}
          onChange={(event) => updateField('endereco', event.target.value)}
          error={errors.endereco}
          required
        />

        <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
          <Input
            id="empresa-site"
            label="Website"
            placeholder="www.empresa.com"
            value={form.site}
            onChange={(event) => updateField('site', event.target.value)}
            error={errors.site}
          />
          <Select
            id="empresa-fuso_horario"
            label="Fuso horário"
            options={timezoneOptions}
            value={form.fuso_horario}
            onChange={(event) => updateField('fuso_horario', event.target.value)}
            error={errors.fuso_horario}
            required
          />
        </div>

        {feedback && (
          <div
            role={feedback.type === 'error' ? 'alert' : 'status'}
            className={`rounded-lg border px-4 py-3 text-sm ${
              feedback.type === 'success'
                ? 'border-primary/30 bg-primary/10 text-foreground'
                : 'border-destructive/30 bg-destructive/10 text-destructive'
            }`}
          >
            {feedback.message}
          </div>
        )}

        <div className="flex justify-end pt-4">
          <Button
            type="submit"
            isLoading={isSaving}
            leadingIcon={<Save className="h-4 w-4" aria-hidden="true" />}
          >
            {isSaving ? 'Salvando...' : 'Salvar alterações'}
          </Button>
        </div>
      </ValidatedForm>

      <section className="border-t border-border pt-6" aria-labelledby="deactivate-empresa-title">
        <div className="rounded-xl border border-destructive/30 bg-destructive/5 p-5">
          <h4 id="deactivate-empresa-title" className="font-semibold text-foreground">
            Desativar empresa
          </h4>
          <p className="mt-1 text-sm text-muted-foreground">
            Bloqueia o acesso de todos os usuários, mas preserva os dados para recuperação.
          </p>

          {!showDeactivationConfirmation ? (
            <Button
              type="button"
              variant="destructiveSoft"
              className="mt-4"
              onClick={() => setShowDeactivationConfirmation(true)}
              leadingIcon={<Trash2 className="h-4 w-4" aria-hidden="true" />}
            >
              Desativar empresa
            </Button>
          ) : (
            <div
              role="alertdialog"
              aria-labelledby="deactivation-confirmation-title"
              className="mt-4 rounded-lg border border-destructive/30 bg-background p-4"
            >
              <p id="deactivation-confirmation-title" className="font-medium text-foreground">
                Confirma a desativação da empresa?
              </p>
              <p className="mt-1 text-sm text-muted-foreground">
                Sua sessão será encerrada e todos os usuários perderão o acesso.
              </p>
              <div className="mt-4 flex flex-wrap justify-end gap-2">
                <Button
                  type="button"
                  variant="outline"
                  onClick={() => setShowDeactivationConfirmation(false)}
                  disabled={isDeactivating}
                >
                  Cancelar
                </Button>
                <Button
                  type="button"
                  variant="destructive"
                  onClick={handleDeactivate}
                  isLoading={isDeactivating}
                  leadingIcon={<Trash2 className="h-4 w-4" aria-hidden="true" />}
                >
                  {isDeactivating ? 'Desativando...' : 'Confirmar desativação'}
                </Button>
              </div>
            </div>
          )}
        </div>
      </section>
    </div>
  )
}
