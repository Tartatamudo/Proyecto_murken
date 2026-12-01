export interface RecetaInsumoOption {
  insumoId: number
  insumoNombre: string
  unidadMedida: string
  cantidad: number
}

export interface RecetaActivaOption {
  id: number
  nombre: string
  cervezaId: number
  cervezaNombre: string
  litrosRendimiento: number
  activa: boolean
  insumos: RecetaInsumoOption[]
}

export interface FaltanteInsumo {
  insumoId: number
  nombre: string
  unidadMedida: string
  requerido: number
  disponible: number
  faltante: number
}

export interface PrevisualizacionInsumo {
  insumoId: number
  nombre: string
  unidadMedida: string
  requerido: number
  disponible: number
  faltante: number
  suficiente: boolean
}

export interface PrevisualizacionProduccion {
  recetaId: number
  recetaNombre: string
  recetaActiva: boolean
  cervezaId: number
  cervezaNombre: string
  litrosRendimiento: number
  puedePreparar: boolean
  insumos: PrevisualizacionInsumo[]
  faltantes: FaltanteInsumo[]
}

export interface ProduccionInsumoItem {
  insumoId: number
  insumoNombre: string
  unidadMedida: string
  cantidadConsumida: number
}

export interface Produccion {
  id: number
  recetaId: number
  recetaNombre: string
  cervezaId: number
  cervezaNombre: string
  litrosProducidos: number
  stockCervezaResultante?: number
  stockResultanteCerveza?: number
  stockResultante?: number
  fecha: string
  observacion: string | null
  insumos: ProduccionInsumoItem[]
  createdAt?: string
}

export interface PrepararProduccionPayload {
  recetaId: number
  observacion?: string | null
}

export interface ProduccionesFilter {
  recetaId?: number
  cervezaId?: number
  desde?: string
  hasta?: string
}
