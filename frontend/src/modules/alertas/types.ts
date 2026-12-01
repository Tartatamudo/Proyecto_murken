export const ESTADOS_ALERTA_FILTRO = ['ACTIVA', 'RESUELTA', 'TODAS'] as const

export type FiltroEstadoAlerta = (typeof ESTADOS_ALERTA_FILTRO)[number]

export type EstadoAlerta = 'ACTIVA' | 'RESUELTA'

export interface AlertaStock {
  id: number
  insumoId: number
  insumoNombre: string
  unidadMedida: string
  insumoActivo: boolean
  estado: EstadoAlerta
  stockActualMomento: number
  stockMinimoMomento: number
  stockActual: number
  stockMinimo: number
  creadaEn: string
  resueltaEn: string | null
}

export interface AlertaResumen {
  totalActivas: number
}
