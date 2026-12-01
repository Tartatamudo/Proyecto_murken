export const ESTADOS_COMPRA = ['ACTIVA', 'ANULADA'] as const

export type EstadoCompra = (typeof ESTADOS_COMPRA)[number]

export interface InsumoActivoOption {
  id: number
  nombre: string
  unidadMedida: string
  stockActual: number
  stockMinimo: number
}

export interface Compra {
  id: number
  insumoId: number
  insumoNombre: string
  unidadMedida: string
  cantidad: number
  costoUnitario: number
  costoTotal: number
  estado: EstadoCompra
  fecha: string
  observacion: string | null
  anuladaEn: string | null
  motivoAnulacion: string | null
  stockResultante: number
  createdAt: string
}

export interface CompraPayload {
  insumoId: number
  cantidad: number
  costoUnitario: number
  costoTotal: number
  observacion?: string | null
}

export interface AnularCompraPayload {
  motivo: string
}

export interface ComprasFilter {
  insumoId?: number
  estado?: EstadoCompra
  desde?: string
  hasta?: string
}
