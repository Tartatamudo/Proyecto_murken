import { apiRequest } from '@/api/client'
import type { KardexFilter, KardexPageResponse } from './types'

export function fetchKardexPage(
  filter?: KardexFilter,
  page = 0,
  size = 25,
): Promise<KardexPageResponse> {
  const params = new URLSearchParams()

  if (filter?.itemTipo) {
    params.set('itemTipo', filter.itemTipo)
  }

  if (filter?.insumoId !== undefined && filter.insumoId !== null) {
    params.set('insumoId', String(filter.insumoId))
  }

  if (filter?.cervezaId !== undefined && filter.cervezaId !== null) {
    params.set('cervezaId', String(filter.cervezaId))
  }

  if (filter?.capacidadBarrilLitros !== undefined && filter.capacidadBarrilLitros !== null) {
    params.set('capacidadBarrilLitros', String(filter.capacidadBarrilLitros))
  }

  if (filter?.tipoMovimiento) {
    params.set('tipoMovimiento', filter.tipoMovimiento)
  }

  if (filter?.origenTipo) {
    params.set('origenTipo', filter.origenTipo)
  }

  const desde = filter?.desde?.trim()
  if (desde) {
    params.set('desde', desde)
  }

  const hasta = filter?.hasta?.trim()
  if (hasta) {
    params.set('hasta', hasta)
  }

  params.set('page', String(page))
  params.set('size', String(size))

  return apiRequest<KardexPageResponse>(`/kardex?${params.toString()}`)
}
