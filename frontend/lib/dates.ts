export function addMonthsToIsoDate(isoDate: string, months: number): string {
  if (!isoDate) return ''
  const [year, mes, day] = isoDate.split('-').map(Number)
  const target = new Date(year, mes - 1 + months, 1)
  const lastDay = new Date(target.getFullYear(), target.getMonth() + 1, 0).getDate()
  const adjustedDay = Math.min(day, lastDay)
  const adjustedMonth = String(target.getMonth() + 1).padStart(2, '0')
  return `${target.getFullYear()}-${adjustedMonth}-${String(adjustedDay).padStart(2, '0')}`
}

export function formatDateBr(isoDate: string): string {
  if (!isoDate) return ''
  const [year, mes, day] = isoDate.split('-')
  return `${day}/${mes}/${year}`
}

// Data local de hoje (fuso do navegador), formato ISO para inputs de data. Evita toISOString (UTC).
export function dataLocalHoje(agora: Date = new Date()): string {
  const ano = agora.getFullYear()
  const mes = String(agora.getMonth() + 1).padStart(2, '0')
  const dia = String(agora.getDate()).padStart(2, '0')
  return `${ano}-${mes}-${dia}`
}
