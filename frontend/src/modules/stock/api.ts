import { apiRequest } from '@/api/client'
import type {
  StockBarrilItem,
  StockCervezaItem,
  StockFilter,
  StockGlobal,
  StockInsumoItem,
} from './types'

type StockQueryKey = 'soloEnAlerta' | 'soloActivos' | 'cervezaId' | 'capacidadLitros' | 'q'

function buildStockQuery(filter: StockFilter | undefined, allowedKeys: StockQueryKey[]): string {
  if (!filter) {
    return ''
  }

  const params = new URLSearchParams()

  if (allowedKeys.includes('soloEnAlerta') && filter.soloEnAlerta === true) {
    params.set('soloEnAlerta', 'true')
  }

  if (allowedKeys.includes('soloActivos') && filter.soloActivos === true) {
    params.set('soloActivos', 'true')
  }

  if (
    allowedKeys.includes('cervezaId') &&
    filter.cervezaId !== undefined &&
    filter.cervezaId !== null &&
    Number.isFinite(filter.cervezaId)
  ) {
    params.set('cervezaId', String(filter.cervezaId))
  }

  if (
    allowedKeys.includes('capacidadLitros') &&
    filter.capacidadLitros !== undefined &&
    filter.capacidadLitros !== null
  ) {
    params.set('capacidadLitros', String(filter.capacidadLitros))
  }

  if (allowedKeys.includes('q')) {
    const q = filter.q?.trim()
    if (q) {
      params.set('q', q)
    }
  }

  return params.toString()
}

export function getStockGlobal(filter?: StockFilter, signal?: AbortSignal): Promise<StockGlobal> {
  const query = buildStockQuery(filter, [
    'soloEnAlerta',
    'soloActivos',
    'cervezaId',
    'capacidadLitros',
    'q',
  ])
  const url = query ? `/stock?${query}` : '/stock'
  return signal ? apiRequest<StockGlobal>(url, { signal }) : apiRequest<StockGlobal>(url)
}

export function getStockInsumos(filter?: StockFilter): Promise<StockInsumoItem[]> {
  const query = buildStockQuery(filter, ['soloEnAlerta', 'soloActivos', 'q'])
  return apiRequest<StockInsumoItem[]>(query ? `/stock/insumos?${query}` : '/stock/insumos')
}

export function getStockCervezas(filter?: StockFilter): Promise<StockCervezaItem[]> {
  const query = buildStockQuery(filter, ['soloActivos', 'q'])
  return apiRequest<StockCervezaItem[]>(query ? `/stock/cervezas?${query}` : '/stock/cervezas')
}

export function getStockBarriles(filter?: StockFilter): Promise<StockBarrilItem[]> {
  const query = buildStockQuery(filter, ['cervezaId', 'capacidadLitros', 'q'])
  return apiRequest<StockBarrilItem[]>(query ? `/stock/barriles?${query}` : '/stock/barriles')
}
