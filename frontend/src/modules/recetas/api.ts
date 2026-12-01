import { apiRequest } from '@/api/client'
import type {
  CervezaOption,
  EstadoRecetaPayload,
  InsumoOption,
  Receta,
  RecetaPayload,
  RecetasFilter,
} from './types'

export function listCervezasActivas(): Promise<CervezaOption[]> {
  return apiRequest<CervezaOption[]>('/cervezas?activo=true')
}

export function listInsumosActivos(): Promise<InsumoOption[]> {
  return apiRequest<InsumoOption[]>('/insumos?activo=true')
}

export function listRecetas(filter?: RecetasFilter): Promise<Receta[]> {
  const params = new URLSearchParams()

  if (filter?.activa !== undefined) {
    params.set('activa', String(filter.activa))
  }

  if (
    filter?.cervezaId !== undefined &&
    filter?.cervezaId !== null &&
    Number.isFinite(filter.cervezaId)
  ) {
    params.set('cervezaId', String(filter.cervezaId))
  }

  const trimmedQuery = filter?.q?.trim()
  if (trimmedQuery) {
    params.set('q', trimmedQuery)
  }

  const query = params.toString()
  return apiRequest<Receta[]>(query ? `/recetas?${query}` : '/recetas')
}

export function getReceta(id: number): Promise<Receta> {
  return apiRequest<Receta>(`/recetas/${id}`)
}

export function createReceta(payload: RecetaPayload): Promise<Receta> {
  return apiRequest<Receta>('/recetas', {
    method: 'POST',
    body: JSON.stringify(payload),
  })
}

export function updateReceta(id: number, payload: RecetaPayload): Promise<Receta> {
  return apiRequest<Receta>(`/recetas/${id}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  })
}

export function updateRecetaEstado(id: number, activa: boolean): Promise<Receta> {
  const body: EstadoRecetaPayload = { activa }
  return apiRequest<Receta>(`/recetas/${id}/estado`, {
    method: 'PATCH',
    body: JSON.stringify(body),
  })
}
