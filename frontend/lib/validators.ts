import { onlyDigits } from './masks'

export function isValidEmail(value: string): boolean {
  return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(value)
}

export function isValidPhone(value: string): boolean {
  return [10, 11].includes(onlyDigits(value).length)
}

export function isValidCnpj(value: string): boolean {
  const cnpj = onlyDigits(value)
  if (cnpj.length !== 14 || /^(\d)\1+$/.test(cnpj)) {
    return false
  }

  const calculateDigit = (numbers: string, weights: number[]): number => {
    const total = numbers
      .split('')
      .reduce((sum, number, index) => sum + Number(number) * weights[index], 0)
    const remainder = total % 11
    return remainder < 2 ? 0 : 11 - remainder
  }

  const firstDigit = calculateDigit(cnpj.slice(0, 12), [5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2])
  const secondDigit = calculateDigit(
    cnpj.slice(0, 12) + firstDigit,
    [6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2],
  )

  return cnpj.endsWith(`${firstDigit}${secondDigit}`)
}

export function isValidCpf(value: string): boolean {
  const cpf = onlyDigits(value)
  if (cpf.length !== 11 || /^(\d)\1+$/.test(cpf)) {
    return false
  }

  const calculateDigit = (numbers: string, initialWeight: number): number => {
    const total = numbers
      .split('')
      .reduce((sum, number, index) => sum + Number(number) * (initialWeight - index), 0)
    const remainder = (total * 10) % 11
    return remainder === 10 ? 0 : remainder
  }

  const firstDigit = calculateDigit(cpf.slice(0, 9), 10)
  const secondDigit = calculateDigit(cpf.slice(0, 9) + firstDigit, 11)
  return cpf.endsWith(`${firstDigit}${secondDigit}`)
}

export function isValidDocument(value: string): boolean {
  const documento = onlyDigits(value)
  return documento.length === 11 ? isValidCpf(documento) : isValidCnpj(documento)
}

export function isValidWebsite(value: string): boolean {
  if (!value.trim()) {
    return true
  }

  try {
    const url = new URL(value)
    return ['http:', 'https:'].includes(url.protocol) && url.hostname.includes('.')
  } catch {
    return false
  }
}
