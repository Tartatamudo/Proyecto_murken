export function round2(value: number): number {
  return Math.round((value + Number.EPSILON) * 100) / 100
}

export function getLitrosEquivalentes(item: {
  capacidadLitros: number
  cantidadLlenos: number
  litrosEquivalentes?: number | null
}): number {
  if (item.litrosEquivalentes !== undefined && item.litrosEquivalentes !== null) {
    return Number(item.litrosEquivalentes)
  }
  return item.capacidadLitros * item.cantidadLlenos
}
