import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { ApiError } from '@/api/client'
import * as alertasApi from '@/modules/alertas/api'
import { useAlertasStore } from '@/modules/alertas/store'
import * as comprasApi from '../api'
import { useComprasStore } from '../store'
import type { Compra, InsumoActivoOption } from '../types'

function makeInsumoOption(overrides: Partial<InsumoActivoOption> = {}): InsumoActivoOption {
  return {
    id: 1,
    nombre: 'Malta Pilsen',
    unidadMedida: 'kg',
    stockActual: 5,
    stockMinimo: 10,
    ...overrides,
  }
}

function makeCompra(overrides: Partial<Compra> = {}): Compra {
  return {
    id: 10,
    insumoId: 1,
    insumoNombre: 'Malta Pilsen',
    unidadMedida: 'kg',
    cantidad: 25,
    costoUnitario: 1200,
    costoTotal: 30000,
    estado: 'ACTIVA',
    fecha: '2026-11-29T05:00:00Z',
    observacion: 'Reposición mensual',
    anuladaEn: null,
    motivoAnulacion: null,
    stockResultante: 30,
    createdAt: '2026-11-29T05:00:00Z',
    ...overrides,
  }
}

describe('useComprasStore', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.restoreAllMocks()
  })

  it('loads active insumos and applies filters when fetching compras', async () => {
    const malta = makeInsumoOption()
    const compra = makeCompra()
    const insumosSpy = vi.spyOn(comprasApi, 'listInsumosActivos').mockResolvedValue([malta])
    const listSpy = vi.spyOn(comprasApi, 'listCompras').mockResolvedValue([compra])

    const store = useComprasStore()
    await store.fetchInsumosActivos()
    await store.fetchCompras({
      insumoId: 1,
      estado: 'ACTIVA',
      desde: ' 2026-11-01 ',
      hasta: '2026-11-30',
    })

    expect(insumosSpy).toHaveBeenCalledTimes(1)
    expect(store.insumosActivos).toEqual([malta])
    expect(listSpy).toHaveBeenCalledWith({
      insumoId: 1,
      estado: 'ACTIVA',
      desde: '2026-11-01',
      hasta: '2026-11-30',
    })
    expect(store.items).toEqual([compra])
    expect(store.loading).toBe(false)
    expect(store.error).toBeNull()

    await store.resetFilters()
    expect(store.filters).toEqual({})
    expect(listSpy).toHaveBeenLastCalledWith({})
  })

  it('registers compra successfully, updates local insumo stock and refreshes alertas', async () => {
    const malta = makeInsumoOption({ id: 1, stockActual: 5, stockMinimo: 10 })
    const created = makeCompra({ id: 11, cantidad: 15, stockResultante: 20 })
    vi.spyOn(comprasApi, 'listInsumosActivos').mockResolvedValue([malta])
    const createSpy = vi.spyOn(comprasApi, 'createCompra').mockResolvedValue(created)
    const alertasSpy = vi.spyOn(alertasApi, 'fetchAlertasResumen').mockResolvedValue({ totalActivas: 0 })

    const alertasStore = useAlertasStore()
    const refrescarSpy = vi.spyOn(alertasStore, 'refrescarResumen')

    const store = useComprasStore()
    await store.fetchInsumosActivos()

    const result = await store.registrarCompra({
      insumoId: 1,
      cantidad: 15,
      costoUnitario: 1200,
      costoTotal: 18000,
      observacion: 'Reposición mensual',
    })

    expect(createSpy).toHaveBeenCalledWith({
      insumoId: 1,
      cantidad: 15,
      costoUnitario: 1200,
      costoTotal: 18000,
      observacion: 'Reposición mensual',
    })
    expect(result).toEqual(created)
    expect(store.items[0]).toEqual(created)
    expect(store.insumosActivos[0]?.stockActual).toBe(20)
    expect(refrescarSpy).toHaveBeenCalledTimes(1)
    expect(alertasSpy).toHaveBeenCalledTimes(1)
  })

  it('annuls compra successfully, updates list and insumo stock, and refreshes alertas', async () => {
    const malta = makeInsumoOption({ id: 1, stockActual: 30 })
    const activa = makeCompra({ id: 10, estado: 'ACTIVA', stockResultante: 30 })
    const anulada = makeCompra({
      id: 10,
      estado: 'ANULADA',
      anuladaEn: '2026-11-29T06:00:00Z',
      motivoAnulacion: 'Error de digitación',
      stockResultante: 5,
    })

    vi.spyOn(comprasApi, 'listInsumosActivos').mockResolvedValue([malta])
    vi.spyOn(comprasApi, 'listCompras').mockResolvedValue([activa])
    const anularSpy = vi.spyOn(comprasApi, 'anularCompra').mockResolvedValue(anulada)
    vi.spyOn(alertasApi, 'fetchAlertasResumen').mockResolvedValue({ totalActivas: 1 })

    const alertasStore = useAlertasStore()
    const refrescarSpy = vi.spyOn(alertasStore, 'refrescarResumen')

    const store = useComprasStore()
    await store.fetchInsumosActivos()
    await store.fetchCompras()

    const result = await store.anularCompra(10, { motivo: 'Error de digitación' })

    expect(anularSpy).toHaveBeenCalledWith(10, { motivo: 'Error de digitación' })
    expect(result).toEqual(anulada)
    expect(store.items).toEqual([anulada])
    expect(store.insumosActivos[0]?.stockActual).toBe(5)
    expect(refrescarSpy).toHaveBeenCalledTimes(1)
  })

  it('captures HTTP 409 Conflict when annulling a compra with insufficient stock', async () => {
    const activa = makeCompra({ id: 10, estado: 'ACTIVA' })
    vi.spyOn(comprasApi, 'listCompras').mockResolvedValue([activa])
    const conflictError = new ApiError('Conflicto', 409, {
      title: 'Stock insuficiente',
      status: 409,
      detail: 'No es posible anular la compra: el stock disponible (4.000 kg) es menor a 25.000 kg.',
    })
    vi.spyOn(comprasApi, 'anularCompra').mockRejectedValue(conflictError)

    const store = useComprasStore()
    await store.fetchCompras()

    const result = await store.anularCompra(10, { motivo: 'Error de ingreso' })

    expect(result).toBeNull()
    expect(store.error).toBe(
      'No es posible anular la compra: el stock disponible (4.000 kg) es menor a 25.000 kg.',
    )
    expect(store.fieldErrors).toEqual({})
    expect(store.items[0]?.estado).toBe('ACTIVA')
  })

  it('captures HTTP 400 validation ProblemDetail with fieldErrors and clears on clearErrors', async () => {
    const validationError = new ApiError('Solicitud inválida', 400, {
      title: 'Solicitud inválida',
      status: 400,
      detail: 'Revisa los datos de la compra',
      errors: {
        cantidad: 'Debe ser mayor que 0',
        costoTotal: 'Debe ser mayor o igual a 0',
      },
    })
    vi.spyOn(comprasApi, 'createCompra').mockRejectedValue(validationError)

    const store = useComprasStore()
    const result = await store.registrarCompra({
      insumoId: 1,
      cantidad: 0,
      costoUnitario: 100,
      costoTotal: -1,
    })

    expect(result).toBeNull()
    expect(store.error).toBe('Revisa los datos de la compra')
    expect(store.fieldErrors).toEqual({
      cantidad: 'Debe ser mayor que 0',
      costoTotal: 'Debe ser mayor o igual a 0',
    })

    store.clearErrors()
    expect(store.error).toBeNull()
    expect(store.fieldErrors).toEqual({})
  })
})
