export const UNIDADES_MEDIDA = ['kg', 'g', 'L', 'mL', 'unidad'] as const

export type UnidadMedida = (typeof UNIDADES_MEDIDA)[number]

export interface Insumo {
  id: number
  nombre: string
  unidadMedida: UnidadMedida
  stockActual: number
  stockMinimo: number
  activo: boolean
  enAlerta: boolean
  createdAt: string
  updatedAt: string
}

export interface InsumoPayload {
  nombre: string
  unidadMedida: UnidadMedida
  stockMinimo: number
}

export interface InsumosFilter {
  activo?: boolean
  q?: string
}

export interface EstadoPayload {
  activo: boolean
}
