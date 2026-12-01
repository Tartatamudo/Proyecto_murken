import { apiRequest } from '@/api/client'
import type { Cerveza, CervezaPayload, CervezasFilter, EstadoPayload } from './types'

export function listCervezas(filter?: CervezasFilter): Promise<Cerveza[]> {
  const params = new URLSearchParams()

  if (filter?.activo !== undefined) {
    params.set('activo', String(filter.activo))
  }

  const trimmedQuery = filter?.q?.trim()
  if (trimmedQuery) {
    params.set('q', trimmedQuery)
  }

  const query = params.toString()
  return apiRequest<Cerveza[]>(query ? `/cervezas?${query}` : '/cervezas')
}

export function getCerveza(id: number): Promise<Cerveza> {
  return apiRequest<Cerveza>(`/cervezas/${id}`)
}

export function createCerveza(payload: CervezaPayload): Promise<Cerveza> {
  return apiRequest<Cerveza>('/cervezas', {
    method: 'POST',
    body: JSON.stringify(payload),
  })
}

export function updateCerveza(id: number, payload: CervezaPayload): Promise<Cerveza> {
  return apiRequest<Cerveza>(`/cervezas/${id}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  })
}

export function updateCervezaEstado(id: number, activo: boolean): Promise<Cerveza> {
  const body: EstadoPayload = { activo }
  return apiRequest<Cerveza>(`/cervezas/${id}/estado`, {
    method: 'PATCH',
    body: JSON.stringify(body),
  })
}
