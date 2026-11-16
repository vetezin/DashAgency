export function onlyDigits(value: string): string {
  return value.replace(/\D/g, '')
}

export function maskCnpj(value: string): string {
  return onlyDigits(value)
    .slice(0, 14)
    .replace(/^(\d{2})(\d)/, '$1.$2')
    .replace(/^(\d{2})\.(\d{3})(\d)/, '$1.$2.$3')
    .replace(/\.(\d{3})(\d)/, '.$1/$2')
    .replace(/(\d{4})(\d)/, '$1-$2')
}

export function maskCpf(value: string): string {
  return onlyDigits(value)
    .slice(0, 11)
    .replace(/^(\d{3})(\d)/, '$1.$2')
    .replace(/^(\d{3})\.(\d{3})(\d)/, '$1.$2.$3')
    .replace(/\.(\d{3})(\d)/, '.$1-$2')
}

export function maskDocument(value: string): string {
  return onlyDigits(value).length <= 11 ? maskCpf(value) : maskCnpj(value)
}

export function maskPhone(value: string): string {
  const digits = onlyDigits(value).slice(0, 11)

  if (digits.length <= 10) {
    return digits
      .replace(/^(\d{2})(\d)/, '($1) $2')
      .replace(/(\d{4})(\d)/, '$1-$2')
  }

  return digits
    .replace(/^(\d{2})(\d)/, '($1) $2')
    .replace(/(\d{5})(\d)/, '$1-$2')
}

export function maskPostalCode(value: string): string {
  return onlyDigits(value)
    .slice(0, 8)
    .replace(/^(\d{5})(\d)/, '$1-$2')
}

export function maskCurrency(value: string): string {
  const digits = onlyDigits(value)
  const valor = Number(digits || '0') / 100

  return new Intl.NumberFormat('pt-BR', {
    style: 'currency',
    currency: 'BRL',
  }).format(valor)
}

export function currencyToNumber(value: string): number {
  return Number(onlyDigits(value)) / 100
}

export function formatCurrency(value: number | string): string {
  const valor = typeof value === 'number' ? value : Number(value)
  return new Intl.NumberFormat('pt-BR', {
    style: 'currency',
    currency: 'BRL',
  }).format(Number.isFinite(valor) ? valor : 0)
}

export function normalizeEmail(value: string): string {
  return value.trim().replace(/\s/g, '').toLowerCase()
}

export function normalizeWebsite(value: string): string {
  const normalized = value.trim()
  if (!normalized || normalized.startsWith('http://') || normalized.startsWith('https://')) {
    return normalized
  }
  return `https://${normalized}`
}
