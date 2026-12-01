export const ITEM_TIPOS_KARDEX = ['INSUMO', 'CERVEZA', 'BARRIL'] as const

export type ItemTipoKardex = (typeof ITEM_TIPOS_KARDEX)[number]

export const TIPOS_MOVIMIENTO_KARDEX = ['ENTRADA', 'SALIDA'] as const

export type TipoMovimientoKardex = (typeof TIPOS_MOVIMIENTO_KARDEX)[number]

export const ORIGENES_MOVIMIENTO_KARDEX = [
  'COMPRA',
  'ANULACION_COMPRA',
  'VENTA',
  'ANULACION_VENTA',
  'PRODUCCION',
  'EMBARRILADO',
  'ANULACION_EMBARRILADO',
] as const

export type OrigenMovimientoKardex = (typeof ORIGENES_MOVIMIENTO_KARDEX)[number]

export const CAPACIDADES_BARRIL = [20, 30, 50] as const

export type CapacidadBarril = (typeof CAPACIDADES_BARRIL)[number]

export interface KardexMovimiento {
  id: number
  fecha: string
  itemTipo: ItemTipoKardex
  insumoId: number | null
  cervezaId: number | null
  barrilStockId: number | null
  capacidadBarrilLitros?: number | null
  itemNombre: string
  unidadMedida: string
  tipoMovimiento: TipoMovimientoKardex
  origenTipo: OrigenMovimientoKardex
  origenId: number
  cantidad: number
  saldoResultante: number
  descripcion: string | null
}

export interface KardexPageResponse {
  content: KardexMovimiento[]
  page: number
  size: number
  totalElements: number
  totalPages: number
  first: boolean
  last: boolean
}

export interface KardexFilter {
  itemTipo?: ItemTipoKardex
  insumoId?: number
  cervezaId?: number
  capacidadBarrilLitros?: number
  tipoMovimiento?: TipoMovimientoKardex
  origenTipo?: OrigenMovimientoKardex
  desde?: string
  hasta?: string
}
