import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import * as client from '@/api/client'
import { ApiError } from '@/api/client'
import * as kardexApi from '../api'
import { useKardexStore } from '../store'
import type { KardexMovimiento, KardexPageResponse } from '../types'

function makeMovimiento(overrides: Partial<KardexMovimiento> = {}): KardexMovimiento {
  return {
    id: 1,
    fecha: '2026-11-29T10:00:00Z',
    itemTipo: 'INSUMO',
    insumoId: 10,
    cervezaId: null,
    barrilStockId: null,
    capacidadBarrilLitros: null,
    itemNombre: 'Malta Pilsen',
    unidadMedida: 'kg',
    tipoMovimiento: 'ENTRADA',
    origenTipo: 'COMPRA',
    origenId: 5,
    cantidad: 25,
    saldoResultante: 25,
    descripcion: 'Compra proveedor',
    ...overrides,
  }
}

function makePageResponse(overrides: Partial<KardexPageResponse> = {}): KardexPageResponse {
  return {
    content: [makeMovimiento()],
    page: 0,
    size: 25,
    totalElements: 1,
    totalPages: 1,
    first: true,
    last: true,
    ...overrides,
  }
}

describe('kardex api', () => {
  beforeEach(() => {
    vi.restoreAllMocks()
  })

  it('serializes non-empty filters plus page and size via apiRequest', async () => {
    const page = makePageResponse()
    const apiSpy = vi.spyOn(client, 'apiRequest').mockResolvedValue(page)

    const result = await kardexApi.fetchKardexPage(
      {
        origenTipo: 'PRODUCCION',
        desde: '  2026-11-01  ',
        hasta: '',
      },
      0,
      25,
    )

    expect(apiSpy).toHaveBeenCalledWith('/kardex?origenTipo=PRODUCCION&desde=2026-11-01&page=0&size=25')
    expect(result).toEqual(page)
  })
})

describe('useKardexStore', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.restoreAllMocks()
  })

  it('loads paginated movimientos and updates pagination metadata', async () => {
    const mov1 = makeMovimiento({ id: 101 })
    const mov2 = makeMovimiento({
      id: 102,
      itemTipo: 'CERVEZA',
      insumoId: null,
      cervezaId: 3,
      itemNombre: 'Amber Ale',
      unidadMedida: 'L',
      origenTipo: 'PRODUCCION',
      origenId: 8,
      cantidad: 200,
      saldoResultante: 200,
    })
    const fetchSpy = vi.spyOn(kardexApi, 'fetchKardexPage').mockResolvedValue(
      makePageResponse({
        content: [mov1, mov2],
        page: 0,
        size: 25,
        totalElements: 40,
        totalPages: 2,
        first: true,
        last: false,
      }),
    )

    const store = useKardexStore()
    await store.fetchMovimientos()

    expect(fetchSpy).toHaveBeenCalledWith({}, 0, 25, expect.any(AbortSignal))
    expect(store.items).toEqual([mov1, mov2])
    expect(store.page).toBe(0)
    expect(store.size).toBe(25)
    expect(store.totalElements).toBe(40)
    expect(store.totalPages).toBe(2)
    expect(store.first).toBe(true)
    expect(store.last).toBe(false)
    expect(store.loading).toBe(false)
    expect(store.error).toBeNull()
  })

  it('applies filters resetting page to 0 and size to 25', async () => {
    const prodMov = makeMovimiento({
      id: 20,
      origenTipo: 'PRODUCCION',
      tipoMovimiento: 'SALIDA',
      origenId: 7,
    })
    const fetchSpy = vi
      .spyOn(kardexApi, 'fetchKardexPage')
      .mockResolvedValueOnce(
        makePageResponse({
          page: 2,
          size: 25,
          totalElements: 75,
          totalPages: 3,
          first: false,
          last: false,
        }),
      )
      .mockResolvedValueOnce(
        makePageResponse({
          content: [prodMov],
          page: 0,
          size: 25,
          totalElements: 1,
          totalPages: 1,
          first: true,
          last: true,
        }),
      )

    const store = useKardexStore()
    await store.fetchMovimientos(2)
    expect(store.page).toBe(2)

    await store.applyFilters({ origenTipo: 'PRODUCCION', desde: '' })

    expect(fetchSpy).toHaveBeenLastCalledWith({ origenTipo: 'PRODUCCION' }, 0, 25, expect.any(AbortSignal))
    expect(store.filters).toEqual({ origenTipo: 'PRODUCCION' })
    expect(store.page).toBe(0)
    expect(store.size).toBe(25)
    expect(store.items).toEqual([prodMov])
  })

  it('navigates pages with nextPage, prevPage, and goToPage respecting boundaries', async () => {
    const fetchSpy = vi
      .spyOn(kardexApi, 'fetchKardexPage')
      .mockResolvedValueOnce(
        makePageResponse({
          page: 0,
          size: 25,
          totalElements: 60,
          totalPages: 3,
          first: true,
          last: false,
        }),
      )
      .mockResolvedValueOnce(
        makePageResponse({
          page: 1,
          size: 25,
          totalElements: 60,
          totalPages: 3,
          first: false,
          last: false,
        }),
      )
      .mockResolvedValueOnce(
        makePageResponse({
          page: 2,
          size: 25,
          totalElements: 60,
          totalPages: 3,
          first: false,
          last: true,
        }),
      )
      .mockResolvedValueOnce(
        makePageResponse({
          page: 1,
          size: 25,
          totalElements: 60,
          totalPages: 3,
          first: false,
          last: false,
        }),
      )

    const store = useKardexStore()
    await store.fetchMovimientos(0)

    await store.prevPage()
    expect(fetchSpy).toHaveBeenCalledTimes(1)

    await store.nextPage()
    expect(fetchSpy).toHaveBeenLastCalledWith({}, 1, 25, expect.any(AbortSignal))
    expect(store.page).toBe(1)

    await store.goToPage(2)
    expect(fetchSpy).toHaveBeenLastCalledWith({}, 2, 25, expect.any(AbortSignal))
    expect(store.last).toBe(true)

    await store.nextPage()
    expect(fetchSpy).toHaveBeenCalledTimes(3)

    await store.prevPage()
    expect(fetchSpy).toHaveBeenLastCalledWith({}, 1, 25, expect.any(AbortSignal))
    expect(store.page).toBe(1)
  })

  it('resets filters to empty object and reloads page 0 size 25', async () => {
    const fetchSpy = vi.spyOn(kardexApi, 'fetchKardexPage').mockResolvedValue(makePageResponse())

    const store = useKardexStore()
    await store.applyFilters({ itemTipo: 'BARRIL', capacidadBarrilLitros: 30 })
    expect(store.filters).toEqual({ itemTipo: 'BARRIL', capacidadBarrilLitros: 30 })

    await store.resetFilters()
    expect(store.filters).toEqual({})
    expect(store.page).toBe(0)
    expect(store.size).toBe(25)
    expect(fetchSpy).toHaveBeenLastCalledWith({}, 0, 25, expect.any(AbortSignal))
  })

  it('captures ApiError ProblemDetail when fetching movimientos fails', async () => {
    const apiError = new ApiError('Rango inválido', 400, {
      title: 'Filtro inválido',
      status: 400,
      detail: 'La fecha desde no puede ser posterior a hasta',
    })
    vi.spyOn(kardexApi, 'fetchKardexPage').mockRejectedValue(apiError)

    const store = useKardexStore()
    await store.fetchMovimientos()

    expect(store.error).toBe('La fecha desde no puede ser posterior a hasta')
    expect(store.loading).toBe(false)
  })
})
