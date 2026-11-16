'use client'

import { ValidatedForm } from './validated-form'

import { LoadingState } from '@/components/dashboard/ui-states'

import { useEffect, useState } from 'react'
import { useRouter } from 'next/navigation'

import { ApiError } from '@/lib/api'
import { Client, ClientPayload, createClient, getClient, updateClient } from '@/lib/clients'
import { maskDocument, maskPhone, normalizeEmail } from '@/lib/masks'
import { isValidDocument, isValidEmail, isValidPhone } from '@/lib/validators'
import { Input, Select, Textarea } from './form-elements'
import { FormActions, FormSection } from './page-components'

type ClientFormValues = {
  nome: string
  companyName: string
  documento: string
  email: string
  telefone: string
  endereco: string
  observacoes: string
  status: 'ativo' | 'inativo'
}

const emptyForm: ClientFormValues = {
  nome: '',
  companyName: '',
  documento: '',
  email: '',
  telefone: '',
  endereco: '',
  observacoes: '',
  status: 'ativo',
}

function clientToForm(client: Client): ClientFormValues {
  return {
    nome: client.nome,
    companyName: client.nome_empresa,
    documento: maskDocument(client.documento),
    email: client.email,
    telefone: maskPhone(client.telefone),
    endereco: client.endereco ?? '',
    observacoes: client.observacoes ?? '',
    status: client.ativo ? 'ativo' : 'inativo',
  }
}

function validateClient(form: ClientFormValues): Record<string, string> {
  const errors: Record<string, string> = {}

  if (form.nome.trim().length < 2) errors.nome = 'Informe o nome do contato.'
  if (form.companyName.trim().length < 2) errors.companyName = 'Informe a empresa do cliente.'
  if (!form.documento.trim()) {
    errors.documento = 'Informe o CPF ou CNPJ.'
  } else if (!isValidDocument(form.documento)) {
    errors.documento = 'Informe um CPF ou CNPJ válido.'
  }
  if (!form.email.trim()) {
    errors.email = 'Informe o e-mail.'
  } else if (!isValidEmail(form.email)) {
    errors.email = 'Informe um e-mail válido.'
  }
  if (!form.telefone.trim()) {
    errors.telefone = 'Informe o telefone.'
  } else if (!isValidPhone(form.telefone)) {
    errors.telefone = 'Informe o telefone com DDD.'
  }

  return errors
}

interface ClientFormProps {
  clientId?: number
}

export function ClientForm({ clientId }: ClientFormProps) {
  const router = useRouter()
  const [form, setForm] = useState<ClientFormValues>(emptyForm)
  const [errors, setErrors] = useState<Record<string, string>>({})
  const [feedback, setFeedback] = useState<string | null>(null)
  const [isLoading, setIsLoading] = useState(Boolean(clientId))
  const [isSaving, setIsSaving] = useState(false)

  useEffect(() => {
    if (!clientId) return

    async function loadClient() {
      try {
        const client = await getClient(clientId as number)
        setForm(clientToForm(client))
      } catch (error) {
        setFeedback(error instanceof ApiError ? error.message : 'Não foi possível carregar o cliente.')
      } finally {
        setIsLoading(false)
      }
    }

    void loadClient()
  }, [clientId])

  const updateField = <K extends keyof ClientFormValues>(field: K, value: ClientFormValues[K]) => {
    setForm((current) => ({ ...current, [field]: value }))
    setErrors((current) => ({ ...current, [field]: '' }))
    setFeedback(null)
  }

  const handleSubmit = async () => {
    const validationErrors = validateClient(form)
    setErrors(validationErrors)
    setFeedback(null)
    if (Object.keys(validationErrors).length > 0) {
      setFeedback('Revise os campos obrigatórios destacados.')
      return
    }

    const payload: ClientPayload = {
      nome: form.nome.trim(),
      nome_empresa: form.companyName.trim(),
      documento: form.documento,
      email: normalizeEmail(form.email),
      telefone: form.telefone,
      endereco: form.endereco.trim() || null,
      observacoes: form.observacoes.trim() || null,
      ativo: form.status === 'ativo',
    }

    setIsSaving(true)
    try {
      if (clientId) {
        await updateClient(clientId, payload)
      } else {
        await createClient(payload)
      }
      router.push('/dashboard/clientes')
    } catch (error) {
      setFeedback(
        error instanceof ApiError
          ? error.message
          : `Não foi possível ${clientId ? 'atualizar' : 'cadastrar'} o cliente.`,
      )
      setIsSaving(false)
    }
  }

  if (isLoading) {
    return <LoadingState message="Carregando cliente..." />
  }

  return (
    <ValidatedForm className="max-w-3xl" onSubmit={() => void handleSubmit()}>
      <FormSection title="Dados do cliente" descricao="Campos com asterisco são obrigatórios.">
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <Input
            id="client-nome"
            label="Nome do contato"
            placeholder="Ex: João Silva"
            value={form.nome}
            onChange={(event) => updateField('nome', event.target.value)}
            error={errors.nome}
            required
          />
          <Input
            id="client-empresa"
            label="Empresa"
            placeholder="Nome da empresa atendida"
            value={form.companyName}
            onChange={(event) => updateField('companyName', event.target.value)}
            error={errors.companyName}
            required
          />
        </div>
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <Input
            id="client-documento"
            label="CPF ou CNPJ"
            placeholder="000.000.000-00"
            value={form.documento}
            onChange={(event) => updateField('documento', maskDocument(event.target.value))}
            error={errors.documento}
            inputMode="numeric"
            required
          />
          <Input
            id="client-email"
            label="E-mail"
            type="email"
            placeholder="contato@empresa.com"
            value={form.email}
            onChange={(event) => updateField('email', normalizeEmail(event.target.value))}
            error={errors.email}
            required
          />
        </div>
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <Input
            id="client-telefone"
            label="Telefone"
            placeholder="(11) 99999-9999"
            value={form.telefone}
            onChange={(event) => updateField('telefone', maskPhone(event.target.value))}
            error={errors.telefone}
            inputMode="tel"
            required
          />
          <Select
            id="client-status"
            label="Status"
            value={form.status}
            onChange={(event) => updateField('status', event.target.value as ClientFormValues['status'])}
            options={[
              { value: 'ativo', label: 'Ativo' },
              { value: 'inativo', label: 'Inativo' },
            ]}
            required
          />
        </div>
        <Input
          id="client-endereco"
          label="Endereço"
          placeholder="Rua, número, bairro, cidade - UF"
          value={form.endereco}
          onChange={(event) => updateField('endereco', event.target.value)}
          maxLength={255}
        />
        <Textarea
          id="client-observacoes"
          label="Observações"
          placeholder="Informações adicionais sobre o cliente..."
          value={form.observacoes}
          onChange={(event) => updateField('observacoes', event.target.value)}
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
        onCancel={() => router.push('/dashboard/clientes')}
        submitLabel={clientId ? 'Salvar alterações' : 'Cadastrar cliente'}
        submitKind={clientId ? 'save' : 'create'}
        isLoading={isSaving}
      />
    </ValidatedForm>
  )
}
