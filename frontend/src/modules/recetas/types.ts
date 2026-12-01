export interface CervezaOption {
  id: number
  nombre: string
  estilo: string | null
  stockLitros: number
  activo: boolean
}

export interface InsumoOption {
  id: number
  nombre: string
  unidadMedida: string
  stockActual: number
  activo: boolean
}

export interface RecetaInsumoItem {
  insumoId: number
  insumoNombre: string
  unidadMedida: string
  cantidad: number
}

export interface Receta {
  id: number
  nombre: string
  cervezaId: number
  cervezaNombre: string
  litrosRendimiento: number
  activa: boolean
  insumos: RecetaInsumoItem[]
  createdAt: string
  updatedAt: string
}

export interface RecetaInsumoPayload {
  insumoId: number
  cantidad: number
}

export interface RecetaPayload {
  nombre: string
  cervezaId: number
  litrosRendimiento: number
  insumos: RecetaInsumoPayload[]
}

export interface RecetasFilter {
  activa?: boolean
  cervezaId?: number
  q?: string
}

export interface EstadoRecetaPayload {
  activa: boolean
}
