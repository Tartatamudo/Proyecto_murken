import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { ApiError } from '@/api/client'
import * as barrilesApi from '../api'
import { useBarrilesStore } from '../store'
import type { BarrilStock, CervezaGranelOption, Embarrilado } from '../types'

function makeCervezaOption(overrides: Partial<CervezaGranelOption> = {}): CervezaGranelOption {
  return {
    id: 1,
    nombre: 'Golden Ale',
    estilo: 'Blonde Ale',
    stockLitros: 150,
    activo: true,
    ...overrides,
  }
}

function makeBarrilStock(overrides: Partial<BarrilStock> = {}): BarrilStock {
  return {
    id: 5,
    cervezaId: 1,
    cervezaNombre: 'Golden Ale',
    capacidadLitros: 30,
    cantidadLlenos: 3,
    litrosEquivalentes: 90,
    updatedAt: '2026-11-29T10:00:00Z',
    ...overrides,
  }
}

function makeEmbarrilado(overrides: Partial<Embarrilado> = {}): Embarrilado {
  return {
    id: 12,
    cervezaId: 1,
    cervezaNombre: 'Golden Ale',
    barrilStockId: 5,
    capacidadLitros: 30,
    cantidadBarriles: 2,
    litrosTotales: 60,
    estado: 'ACTIVO',
    fecha: '2026-11-29T10:00:00Z',
    observacion: 'Turno mañana',
    anuladoEn: null,
    motivoAnulacion: null,
    stockCervezaResultante: 90,
    cantidadBarrilesResultante: 3,
    createdAt: '2026-11-29T10:00:00Z',
    ...overrides,
  }
}

describe('useBarrilesStore', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.restoreAllMocks()
  })

  it('loads stock, embarrilados history and cervezas activas with filters and resets embarrilados filters', async () => {
    const cerveza = makeCervezaOption()
    const stockItem = makeBarrilStock()
    const embarrilado = makeEmbarrilado()

    const cervezasSpy = vi.spyOn(barrilesApi, 'listCervezasActivas').mockResolvedValue([cerveza])
    const stockSpy = vi.spyOn(barrilesApi, 'listBarrilesStock').mockResolvedValue([stockItem])
    const historialSpy = vi.spyOn(barrilesApi, 'listEmbarrilados').mockResolvedValue([embarrilado])

    const store = useBarrilesStore()
    await store.fetchCervezasActivas()
    await store.fetchStock({ cervezaId: 1, capacidadLitros: 30 })
    await store.fetchEmbarrilados({
      cervezaId: 1,
      estado: 'ACTIVO',
      desde: ' 2026-11-01 ',
      hasta: '2026-11-30',
    })

    expect(cervezasSpy).toHaveBeenCalledTimes(1)
    expect(store.cervezasActivas).toEqual([cerveza])
    expect(stockSpy).toHaveBeenCalledWith({ cervezaId: 1, capacidadLitros: 30 })
    expect(store.stock).toEqual([stockItem])
    expect(historialSpy).toHaveBeenCalledWith({
      cervezaId: 1,
      estado: 'ACTIVO',
      desde: '2026-11-01',
      hasta: '2026-11-30',
    })
    expect(store.embarrilados).toEqual([embarrilado])
    expect(store.loading).toBe(false)
    expect(store.error).toBeNull()

    await store.resetEmbarriladosFilters()
    expect(store.embarriladosFilters).toEqual({})
    expect(historialSpy).toHaveBeenLastCalledWith({})
  })

  it('registers embarrilado successfully and refreshes stock, embarrilados and cervezasActivas', async () => {
    const created = makeEmbarrilado({
      id: 20,
      capacidadLitros: 50,
      cantidadBarriles: 2,
      litrosTotales: 100,
    })
    const updatedCerveza = makeCervezaOption({ stockLitros: 50 })
    const updatedStock = makeBarrilStock({ capacidadLitros: 50, cantidadLlenos: 2, litrosEquivalentes: 100 })

    const embarrilarSpy = vi.spyOn(barrilesApi, 'embarrilar').mockResolvedValue(created)
    const stockSpy = vi.spyOn(barrilesApi, 'listBarrilesStock').mockResolvedValue([updatedStock])
    const historialSpy = vi.spyOn(barrilesApi, 'listEmbarrilados').mockResolvedValue([created])
    const cervezasSpy = vi.spyOn(barrilesApi, 'listCervezasActivas').mockResolvedValue([updatedCerveza])

    const store = useBarrilesStore()
    const result = await store.embarrilar({
      cervezaId: 1,
      capacidadLitros: 50,
      cantidadBarriles: 2,
      observacion: 'Turno mañana',
    })

    expect(embarrilarSpy).toHaveBeenCalledWith({
      cervezaId: 1,
      capacidadLitros: 50,
      cantidadBarriles: 2,
      observacion: 'Turno mañana',
    })
    expect(result).toEqual(created)
    expect(stockSpy).toHaveBeenCalledTimes(1)
    expect(historialSpy).toHaveBeenCalledTimes(1)
    expect(cervezasSpy).toHaveBeenCalledTimes(1)
    expect(store.stock).toEqual([updatedStock])
    expect(store.embarrilados).toEqual([created])
    expect(store.cervezasActivas).toEqual([updatedCerveza])
    expect(store.saving).toBe(false)
    expect(store.error).toBeNull()
  })

  it('captures HTTP 409 Conflict when granel liters are insufficient to embarrilar', async () => {
    const conflictError = new ApiError('Conflicto', 409, {
      title: 'Litros insuficientes',
      status: 409,
      detail: 'Stock a granel insuficiente: se requieren 150.000 L y hay 40.000 L disponibles.',
    })
    vi.spyOn(barrilesApi, 'embarrilar').mockRejectedValue(conflictError)

    const store = useBarrilesStore()
    const result = await store.embarrilar({
      cervezaId: 1,
      capacidadLitros: 50,
      cantidadBarriles: 3,
    })

    expect(result).toBeNull()
    expect(store.error).toBe(
      'Stock a granel insuficiente: se requieren 150.000 L y hay 40.000 L disponibles.',
    )
    expect(store.fieldErrors).toEqual({})
    expect(store.saving).toBe(false)

    store.clearErrors()
    expect(store.error).toBeNull()
    expect(store.fieldErrors).toEqual({})
  })

  it('annuls embarrilado successfully and refreshes stock, embarrilados and cervezasActivas', async () => {
    const anulado = makeEmbarrilado({
      id: 12,
      estado: 'ANULADO',
      anuladoEn: '2026-11-29T12:00:00Z',
      motivoAnulacion: 'Error de capacidad',
    })
    const stockRestante = makeBarrilStock({ cantidadLlenos: 1, litrosEquivalentes: 30 })
    const cervezaActualizada = makeCervezaOption({ stockLitros: 210 })

    const anularSpy = vi.spyOn(barrilesApi, 'anularEmbarrilado').mockResolvedValue(anulado)
    const stockSpy = vi.spyOn(barrilesApi, 'listBarrilesStock').mockResolvedValue([stockRestante])
    const historialSpy = vi.spyOn(barrilesApi, 'listEmbarrilados').mockResolvedValue([anulado])
    const cervezasSpy = vi.spyOn(barrilesApi, 'listCervezasActivas').mockResolvedValue([cervezaActualizada])

    const store = useBarrilesStore()
    const result = await store.anularEmbarrilado(12, { motivo: 'Error de capacidad' })

    expect(anularSpy).toHaveBeenCalledWith(12, { motivo: 'Error de capacidad' })
    expect(result).toEqual(anulado)
    expect(stockSpy).toHaveBeenCalledTimes(1)
    expect(historialSpy).toHaveBeenCalledTimes(1)
    expect(cervezasSpy).toHaveBeenCalledTimes(1)
    expect(store.stock).toEqual([stockRestante])
    expect(store.embarrilados).toEqual([anulado])
    expect(store.cervezasActivas).toEqual([cervezaActualizada])
  })

  it('captures HTTP 409 Conflict when annulling an embarrilado whose barrels were already sold', async () => {
    const activa = makeEmbarrilado({ id: 15, estado: 'ACTIVO', cantidadBarriles: 4 })
    vi.spyOn(barrilesApi, 'listEmbarrilados').mockResolvedValue([activa])

    const conflictError = new ApiError('Conflicto', 409, {
      title: 'Barriles insuficientes',
      status: 409,
      detail: 'No es posible anular: solo quedan 1 barril(es) lleno(s) de 30 L disponibles.',
    })
    vi.spyOn(barrilesApi, 'anularEmbarrilado').mockRejectedValue(conflictError)

    const store = useBarrilesStore()
    await store.fetchEmbarrilados()

    const result = await store.anularEmbarrilado(15, { motivo: 'Intento de anulación' })

    expect(result).toBeNull()
    expect(store.error).toBe(
      'No es posible anular: solo quedan 1 barril(es) lleno(s) de 30 L disponibles.',
    )
    expect(store.embarrilados[0]?.estado).toBe('ACTIVO')
  })
})
