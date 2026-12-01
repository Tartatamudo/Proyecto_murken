import { apiRequest } from '@/api/client'
import type { EstadoPayload, Insumo, InsumoPayload, InsumosFilter } from './types'

export function listInsumos(filter?: InsumosFilter): Promise<Insumo[]> {
  const params = new URLSearchParams()

  if (filter?.activo !== undefined) {
    params.set('activo', String(filter.activo))
  }

  const trimmedQuery = filter?.q?.trim()
  if (trimmedQuery) {
    params.set('q', trimmedQuery)
  }

  const query = params.toString()
  return apiRequest<Insumo[]>(query ? `/insumos?${query}` : '/insumos')
}

export function getInsumo(id: number): Promise<Insumo> {
  return apiRequest<Insumo>(`/insumos/${id}`)
}

export function createInsumo(payload: InsumoPayload): Promise<Insumo> {
  return apiRequest<Insumo>('/insumos', {
    method: 'POST',
    body: JSON.stringify(payload),
  })
}

export function updateInsumo(id: number, payload: InsumoPayload): Promise<Insumo> {
  return apiRequest<Insumo>(`/insumos/${id}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  })
}

export function updateInsumoEstado(id: number, activo: boolean): Promise<Insumo> {
  const body: EstadoPayload = { activo }
  return apiRequest<Insumo>(`/insumos/${id}/estado`, {
    method: 'PATCH',
    body: JSON.stringify(body),
  })
}
