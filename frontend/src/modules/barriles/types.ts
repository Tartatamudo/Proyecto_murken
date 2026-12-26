import { CAPACIDADES_BARRIL, type CapacidadBarril } from '@/constants/barriles'

export { CAPACIDADES_BARRIL, type CapacidadBarril }

export const ESTADOS_EMBARRILADO = ['ACTIVO', 'ANULADO'] as const

export type EstadoEmbarrilado = (typeof ESTADOS_EMBARRILADO)[number]

export interface CervezaGranelOption {
  id: number
  nombre: string
  estilo: string | null
  stockLitros: number
  activo: boolean
}

export interface BarrilStock {
  id: number
  cervezaId: number
  cervezaNombre: string
  capacidadLitros: CapacidadBarril
  cantidadLlenos: number
  litrosEquivalentes?: number
  updatedAt?: string
}

export interface Embarrilado {
  id: number
  cervezaId: number
  cervezaNombre: string
  barrilStockId: number
  capacidadLitros: CapacidadBarril
  cantidadBarriles: number
  litrosTotales: number
  estado: EstadoEmbarrilado
  fecha: string
  observacion: string | null
  anuladoEn: string | null
  motivoAnulacion: string | null
  stockCervezaResultante?: number
  cantidadBarrilesResultante?: number
  createdAt?: string
}

export interface EmbarrilarPayload {
  cervezaId: number
  capacidadLitros: CapacidadBarril
  cantidadBarriles: number
  observacion?: string | null
}

export interface AnularEmbarriladoPayload {
  motivo: string
}

export interface BarrilStockFilter {
  cervezaId?: number
  capacidadLitros?: CapacidadBarril
}

export interface EmbarriladosFilter {
  cervezaId?: number
  estado?: EstadoEmbarrilado
  desde?: string
  hasta?: string
}
