export const TIPOS_VENTA = ['GRANEL', 'BARRIL'] as const

export type TipoVenta = (typeof TIPOS_VENTA)[number]

export const ESTADOS_VENTA = ['ACTIVA', 'ANULADA'] as const

export type EstadoVenta = (typeof ESTADOS_VENTA)[number]

import { CAPACIDADES_BARRIL, type CapacidadBarril } from '@/constants/barriles'

export { CAPACIDADES_BARRIL, type CapacidadBarril }

export interface CervezaVentaOption {
  id: number
  nombre: string
  estilo: string | null
  stockLitros: number
  activo: boolean
}

export interface BarrilStockOption {
  id: number
  cervezaId: number
  cervezaNombre: string
  capacidadLitros: CapacidadBarril
  cantidadLlenos: number
  litrosEquivalentes?: number
  updatedAt?: string
}

export interface Venta {
  id: number
  cervezaId: number
  cervezaNombre: string
  tipoVenta: TipoVenta
  barrilStockId: number | null
  capacidadBarrilLitros: CapacidadBarril | null
  cantidadBarriles: number | null
  litros: number
  precioUnitario: number
  precioTotal: number
  estado: EstadoVenta
  fecha: string
  observacion: string | null
  anuladaEn: string | null
  motivoAnulacion: string | null
  stockCervezaResultante?: number | null
  cantidadBarrilesResultante?: number | null
  createdAt?: string
}

export interface VentaPayload {
  cervezaId: number
  tipoVenta: TipoVenta
  litros?: number | null
  capacidadBarrilLitros?: CapacidadBarril | null
  cantidadBarriles?: number | null
  precioUnitario: number
  precioTotal: number
  observacion?: string | null
}

export interface AnularVentaPayload {
  motivo: string
}

export interface VentasFilter {
  cervezaId?: number
  tipoVenta?: TipoVenta
  estado?: EstadoVenta
  desde?: string
  hasta?: string
}
