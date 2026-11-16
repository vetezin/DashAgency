type Field = HTMLInputElement | HTMLSelectElement | HTMLTextAreaElement

export function fieldError(field: Field): string {
  if (field.disabled || field.type === 'hidden') return ''
  if (field.required && (!field.value.trim() || ((field.type === 'checkbox' || field.type === 'radio') && !(field as HTMLInputElement).checked))) return 'Campo obrigatório'
  if (!field.value) return ''
  if (field.validity.typeMismatch) return field.type === 'email' ? 'Informe um e-mail válido' : 'Informe um endereço válido'
  if (field.validity.badInput) return 'Informe um número válido'
  if ('minLength' in field && field.minLength > 0 && field.value.length < field.minLength) return `Use pelo menos ${field.minLength} caracteres`
  if (field.validity.patternMismatch) return field.title || 'Informe um valor no formato solicitado'
  if (field.validity.rangeUnderflow) return `Informe um valor maior ou igual a ${(field as HTMLInputElement).min}`
  if (field.validity.rangeOverflow) return `Informe um valor menor ou igual a ${(field as HTMLInputElement).max}`
  if (field.validity.stepMismatch) return 'Informe um valor válido'
  return ''
}

export function focusFirstInvalid(root: Pick<HTMLElement, 'querySelector'>) {
  const first = root.querySelector<HTMLElement>('[aria-invalid="true"]:not([disabled])')
  first?.focus({ preventScroll: true })
  first?.scrollIntoView({ block: 'center', behavior: 'smooth' })
}
