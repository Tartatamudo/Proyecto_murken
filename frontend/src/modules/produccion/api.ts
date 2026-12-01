import { apiRequest } from '@/api/client'
import type {
  PrepararProduccionPayload,
  PrevisualizacionProduccion,
  Produccion,
  ProduccionesFilter,
  RecetaActivaOption,
} from './types'

export function listRecetasActivas(): Promise<RecetaActivaOption[]> {
  return apiRequest<RecetaActivaOption[]>('/recetas?activa=true')
}

export function previsualizarProduccion(recetaId: number): Promise<PrevisualizacionProduccion> {
  return apiRequest<PrevisualizacionProduccion>(`/producciones/previsualizar/${recetaId}`)
}

export function prepararProduccion(payload: PrepararProduccionPayload): Promise<Produccion> {
  return apiRequest<Produccion>('/producciones/preparar', {
    method: 'POST',
    body: JSON.stringify(payload),
  })
}

export function listProducciones(filter?: ProduccionesFilter): Promise<Produccion[]> {
  const params = new URLSearchParams()

  if (filter?.recetaId !== undefined && filter?.recetaId !== null && Number.isFinite(filter.recetaId)) {
    params.set('recetaId', String(filter.recetaId))
  }

  if (filter?.cervezaId !== undefined && filter?.cervezaId !== null && Number.isFinite(filter.cervezaId)) {
    params.set('cervezaId', String(filter.cervezaId))
  }

  const desde = filter?.desde?.trim()
  if (desde) {
    params.set('desde', desde)
  }

  const hasta = filter?.hasta?.trim()
  if (hasta) {
    params.set('hasta', hasta)
  }

  const query = params.toString()
  return apiRequest<Produccion[]>(query ? `/producciones?${query}` : '/producciones')
}

export function getProduccion(id: number): Promise<Produccion> {
  return apiRequest<Produccion>(`/producciones/${id}`)
}
