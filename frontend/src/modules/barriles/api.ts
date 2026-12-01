import { apiRequest } from '@/api/client'
import type {
  AnularEmbarriladoPayload,
  BarrilStock,
  BarrilStockFilter,
  CervezaGranelOption,
  Embarrilado,
  EmbarriladosFilter,
  EmbarrilarPayload,
} from './types'

export function listCervezasActivas(): Promise<CervezaGranelOption[]> {
  return apiRequest<CervezaGranelOption[]>('/cervezas?activo=true')
}

export function listBarrilesStock(filter?: BarrilStockFilter): Promise<BarrilStock[]> {
  const params = new URLSearchParams()

  if (
    filter?.cervezaId !== undefined &&
    filter?.cervezaId !== null &&
    Number.isFinite(filter.cervezaId)
  ) {
    params.set('cervezaId', String(filter.cervezaId))
  }

  if (filter?.capacidadLitros !== undefined && filter?.capacidadLitros !== null) {
    params.set('capacidadLitros', String(filter.capacidadLitros))
  }

  const query = params.toString()
  return apiRequest<BarrilStock[]>(query ? `/barriles/stock?${query}` : '/barriles/stock')
}

export function listEmbarrilados(filter?: EmbarriladosFilter): Promise<Embarrilado[]> {
  const params = new URLSearchParams()

  if (
    filter?.cervezaId !== undefined &&
    filter?.cervezaId !== null &&
    Number.isFinite(filter.cervezaId)
  ) {
    params.set('cervezaId', String(filter.cervezaId))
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
  return apiRequest<Embarrilado[]>(
    query ? `/barriles/embarrilados?${query}` : '/barriles/embarrilados',
  )
}

export function embarrilar(payload: EmbarrilarPayload): Promise<Embarrilado> {
  return apiRequest<Embarrilado>('/barriles/embarrilar', {
    method: 'POST',
    body: JSON.stringify(payload),
  })
}

export function anularEmbarrilado(
  id: number,
  payload: AnularEmbarriladoPayload,
): Promise<Embarrilado> {
  return apiRequest<Embarrilado>(`/barriles/embarrilados/${id}/anular`, {
    method: 'POST',
    body: JSON.stringify(payload),
  })
}
