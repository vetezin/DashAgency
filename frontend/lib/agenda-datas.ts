export function chaveData(data: Date): string {
  return `${data.getFullYear()}-${String(data.getMonth() + 1).padStart(2, '0')}-${String(data.getDate()).padStart(2, '0')}`
}

export function diasCalendario(mes: Date): Date[] {
  const quantidade = new Date(mes.getFullYear(), mes.getMonth() + 1, 0).getDate()
  return Array.from({ length: quantidade }, (_, indice) => new Date(mes.getFullYear(), mes.getMonth(), indice + 1))
}
