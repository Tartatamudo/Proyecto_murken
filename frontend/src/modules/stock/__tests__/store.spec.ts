import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import * as client from '@/api/client'
import { ApiError } from '@/api/client'
import * as stockApi from '../api'
import { useStockStore } from '../store'
import type {
  StockBarrilItem,
  StockCervezaItem,
  StockGlobal,
  StockInsumoItem,
} from '../types'

function makeInsumo(overrides: Partial<StockInsumoItem> = {}): StockInsumoItem {
  return {
    id: 1,
    nombre: 'Malta Pilsen',
    unidadMedida: 'kg',
    stockActual: 25,
    stockMinimo: 10,
    activo: true,
    enAlerta: false,
    updatedAt: '2026-11-29T10:00:00Z',
    ...overrides,
  }
}

function makeCerveza(overrides: Partial<StockCervezaItem> = {}): StockCervezaItem {
  return {
    id: 1,
    nombre: 'Murken Amber',
    estilo: 'Amber Ale',
    stockLitros: 120.5,
    activo: true,
    updatedAt: '2026-11-29T10:00:00Z',
    ...overrides,
  }
}

function makeBarril(overrides: Partial<StockBarrilItem> = {}): StockBarrilItem {
  return {
    id: 1,
    cervezaId: 1,
    cervezaNombre: 'Murken Amber',
    capacidadLitros: 30,
    cantidadLlenos: 4,
    litrosEquivalentes: 120,
    updatedAt: '2026-11-29T10:00:00Z',
    ...overrides,
  }
}

function makeStockGlobal(overrides: Partial<StockGlobal> = {}): StockGlobal {
  return {
    insumos: [makeInsumo()],
    cervezas: [makeCerveza()],
    barriles: [makeBarril()],
    ...overrides,
  }
}

describe('stock api', () => {
  beforeEach(() => {
    vi.restoreAllMocks()
  })

  it('calls GET /stock and sub-endpoints with clean URLSearchParams', async () => {
    const payload = makeStockGlobal()
    const apiSpy = vi.spyOn(client, 'apiRequest').mockResolvedValue(payload)

    await stockApi.getStockGlobal({
      soloEnAlerta: true,
      soloActivos: false,
      capacidadLitros: 30,
      q: '  Malta  ',
    })
    expect(apiSpy).toHaveBeenCalledWith('/stock?soloEnAlerta=true&capacidadLitros=30&q=Malta')

    await stockApi.getStockGlobal({
      soloEnAlerta: false,
      soloActivos: false,
      capacidadLitros: null,
      q: '   ',
    })
    expect(apiSpy).toHaveBeenLastCalledWith('/stock')

    await stockApi.getStockInsumos({ soloEnAlerta: true, soloActivos: true, q: 'Lúpulo' })
    expect(apiSpy).toHaveBeenLastCalledWith(
      '/stock/insumos?soloEnAlerta=true&soloActivos=true&q=L%C3%BApulo',
    )

    await stockApi.getStockCervezas({ soloActivos: true, q: 'IPA' })
    expect(apiSpy).toHaveBeenLastCalledWith('/stock/cervezas?soloActivos=true&q=IPA')

    await stockApi.getStockBarriles({ cervezaId: 2, capacidadLitros: 50 })
    expect(apiSpy).toHaveBeenLastCalledWith('/stock/barriles?cervezaId=2&capacidadLitros=50')
  })
})

describe('useStockStore', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.restoreAllMocks()
  })

  it('fetches global stock with filters and computes summary getters', async () => {
    const insumoAlerta = makeInsumo({
      id: 1,
      nombre: 'Lúpulo Citra',
      unidadMedida: 'g',
      stockActual: 50,
      stockMinimo: 100,
      enAlerta: true,
    })
    const insumoOk = makeInsumo({
      id: 2,
      nombre: 'Malta Pale',
      unidadMedida: 'kg',
      stockActual: 40,
      stockMinimo: 10,
      enAlerta: false,
    })
    const cerveza1 = makeCerveza({ id: 1, nombre: 'Murken Amber', stockLitros: 80 })
    const cerveza2 = makeCerveza({ id: 2, nombre: 'Murken Stout', stockLitros: 45.5 })
    const barril1 = makeBarril({
      id: 1,
      capacidadLitros: 20,
      cantidadLlenos: 3,
      litrosEquivalentes: 60,
    })
    const barril2 = makeBarril({
      id: 2,
      capacidadLitros: 50,
      cantidadLlenos: 2,
      litrosEquivalentes: 100,
    })

    const spy = vi.spyOn(stockApi, 'getStockGlobal').mockResolvedValue(
      makeStockGlobal({
        insumos: [insumoAlerta, insumoOk],
        cervezas: [cerveza1, cerveza2],
        barriles: [barril1, barril2],
      }),
    )

    const store = useStockStore()
    await store.fetchStockGlobal({
      soloEnAlerta: true,
      soloActivos: true,
      capacidadLitros: 20,
      q: 'Murken',
    })

    expect(spy).toHaveBeenCalledWith(
      {
        soloEnAlerta: true,
        soloActivos: true,
        capacidadLitros: 20,
        q: 'Murken',
      },
      expect.any(AbortSignal),
    )
    expect(store.insumos).toEqual([insumoAlerta, insumoOk])
    expect(store.cervezas).toEqual([cerveza1, cerveza2])
    expect(store.barriles).toEqual([barril1, barril2])
    expect(store.totalInsumosEnAlerta).toBe(1)
    expect(store.totalLitrosGranel).toBe(125.5)
    expect(store.totalBarrilesLlenos).toBe(5)
    expect(store.totalLitrosEnBarriles).toBe(160)
    expect(store.loading).toBe(false)
    expect(store.error).toBeNull()
  })

  it('fetches insumos individually via fetchInsumos', async () => {
    const insumo = makeInsumo({ id: 9, enAlerta: true, stockActual: 2, stockMinimo: 5 })
    const spy = vi.spyOn(stockApi, 'getStockInsumos').mockResolvedValue([insumo])

    const store = useStockStore()
    await store.fetchInsumos({ soloEnAlerta: true, q: 'Levadura' })

    expect(spy).toHaveBeenCalledWith({
      soloEnAlerta: true,
      soloActivos: false,
      capacidadLitros: null,
      q: 'Levadura',
    })
    expect(store.insumos).toEqual([insumo])
    expect(store.totalInsumosEnAlerta).toBe(1)
  })

  it('resets filters and reloads global stock', async () => {
    const spy = vi.spyOn(stockApi, 'getStockGlobal').mockResolvedValue(makeStockGlobal())

    const store = useStockStore()
    await store.setFilters({
      soloEnAlerta: true,
      soloActivos: true,
      capacidadLitros: 50,
      q: 'IPA',
    })
    expect(store.filters).toEqual({
      soloEnAlerta: true,
      soloActivos: true,
      capacidadLitros: 50,
      q: 'IPA',
    })

    await store.resetFilters()
    expect(store.filters).toEqual({
      soloEnAlerta: false,
      soloActivos: false,
      capacidadLitros: null,
      q: '',
    })
    expect(spy).toHaveBeenLastCalledWith(
      {
        soloEnAlerta: false,
        soloActivos: false,
        capacidadLitros: null,
        q: '',
      },
      expect.any(AbortSignal),
    )
  })

  it('captures ApiError ProblemDetail in error state', async () => {
    const apiError = new ApiError('Consulta inválida', 400, {
      title: 'Error de parámetros',
      status: 400,
      detail: 'La capacidad de barril debe ser 20, 30 o 50 L',
    })
    vi.spyOn(stockApi, 'getStockGlobal').mockRejectedValue(apiError)

    const store = useStockStore()
    await store.fetchStockGlobal()

    expect(store.error).toBe('La capacidad de barril debe ser 20, 30 o 50 L')
    expect(store.loading).toBe(false)
  })
})
