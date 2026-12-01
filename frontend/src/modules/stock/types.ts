export const CAPACIDADES_BARRIL = [20, 30, 50] as const

export type CapacidadBarril = (typeof CAPACIDADES_BARRIL)[number]

export interface StockInsumoItem {
  id: number
  nombre: string
  unidadMedida: string
  stockActual: number
  stockMinimo: number
  activo: boolean
  enAlerta: boolean
  updatedAt: string
}

export interface StockCervezaItem {
  id: number
  nombre: string
  estilo: string | null
  stockLitros: number
  activo: boolean
  updatedAt: string
}

export interface StockBarrilItem {
  id: number
  cervezaId: number
  cervezaNombre: string
  capacidadLitros: CapacidadBarril
  cantidadLlenos: number
  litrosEquivalentes: number
  updatedAt: string
}

export interface StockGlobal {
  insumos: StockInsumoItem[]
  cervezas: StockCervezaItem[]
  barriles: StockBarrilItem[]
}

export interface StockFilter {
  soloEnAlerta?: boolean
  soloActivos?: boolean
  cervezaId?: number
  capacidadLitros?: CapacidadBarril | null
  q?: string
}
