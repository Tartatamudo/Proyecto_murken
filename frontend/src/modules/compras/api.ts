import { apiRequest } from '@/api/client'
import type {
  AnularCompraPayload,
  Compra,
  CompraPayload,
  ComprasFilter,
  InsumoActivoOption,
} from './types'

export function listInsumosActivos(): Promise<InsumoActivoOption[]> {
  return apiRequest<InsumoActivoOption[]>('/insumos?activo=true')
}

export function listCompras(filter?: ComprasFilter): Promise<Compra[]> {
  const params = new URLSearchParams()

  if (filter?.insumoId !== undefined && filter?.insumoId !== null && Number.isFinite(filter.insumoId)) {
    params.set('insumoId', String(filter.insumoId))
  }

  if (filter?.estado) {
    params.set('estado', filter.estado)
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
  return apiRequest<Compra[]>(query ? `/compras?${query}` : '/compras')
}

export function getCompra(id: number): Promise<Compra> {
  return apiRequest<Compra>(`/compras/${id}`)
}

export function createCompra(payload: CompraPayload): Promise<Compra> {
  return apiRequest<Compra>('/compras', {
    method: 'POST',
    body: JSON.stringify(payload),
  })
}

export function anularCompra(id: number, payload: AnularCompraPayload): Promise<Compra> {
  return apiRequest<Compra>(`/compras/${id}/anular`, {
    method: 'POST',
    body: JSON.stringify(payload),
  })
}
