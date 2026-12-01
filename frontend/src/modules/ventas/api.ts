import { apiRequest } from '@/api/client'
import type {
  AnularVentaPayload,
  BarrilStockOption,
  CervezaVentaOption,
  Venta,
  VentaPayload,
  VentasFilter,
} from './types'

export function listCervezasActivas(): Promise<CervezaVentaOption[]> {
  return apiRequest<CervezaVentaOption[]>('/cervezas?activo=true')
}

export function listBarrilesStock(): Promise<BarrilStockOption[]> {
  return apiRequest<BarrilStockOption[]>('/barriles/stock')
}

export function listVentas(filter?: VentasFilter): Promise<Venta[]> {
  const params = new URLSearchParams()

  if (
    filter?.cervezaId !== undefined &&
    filter?.cervezaId !== null &&
    Number.isFinite(filter.cervezaId)
  ) {
    params.set('cervezaId', String(filter.cervezaId))
  }

  if (filter?.tipoVenta) {
    params.set('tipoVenta', filter.tipoVenta)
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
  return apiRequest<Venta[]>(query ? `/ventas?${query}` : '/ventas')
}

export function getVenta(id: number): Promise<Venta> {
  return apiRequest<Venta>(`/ventas/${id}`)
}

export function createVenta(payload: VentaPayload): Promise<Venta> {
  return apiRequest<Venta>('/ventas', {
    method: 'POST',
    body: JSON.stringify(payload),
  })
}

export function anularVenta(id: number, payload: AnularVentaPayload): Promise<Venta> {
  return apiRequest<Venta>(`/ventas/${id}/anular`, {
    method: 'POST',
    body: JSON.stringify(payload),
  })
}
