import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { ApiError } from '@/api/client'
import * as ventasApi from '../api'
import { useVentasStore } from '../store'
import type { BarrilStockOption, CervezaVentaOption, Venta } from '../types'

function makeCervezaOption(overrides: Partial<CervezaVentaOption> = {}): CervezaVentaOption {
  return {
    id: 1,
    nombre: 'Golden Ale',
    estilo: 'Blonde Ale',
    stockLitros: 120,
    activo: true,
    ...overrides,
  }
}

function makeBarrilStock(overrides: Partial<BarrilStockOption> = {}): BarrilStockOption {
  return {
    id: 5,
    cervezaId: 1,
    cervezaNombre: 'Golden Ale',
    capacidadLitros: 30,
    cantidadLlenos: 4,
    litrosEquivalentes: 120,
    updatedAt: '2026-11-29T10:00:00Z',
    ...overrides,
  }
}

function makeVenta(overrides: Partial<Venta> = {}): Venta {
  return {
    id: 10,
    cervezaId: 1,
    cervezaNombre: 'Golden Ale',
    tipoVenta: 'GRANEL',
    barrilStockId: null,
    capacidadBarrilLitros: null,
    cantidadBarriles: null,
    litros: 25,
    precioUnitario: 3000,
    precioTotal: 75000,
    estado: 'ACTIVA',
    fecha: '2026-11-29T12:00:00Z',
    observacion: 'Venta directa',
    anuladaEn: null,
    motivoAnulacion: null,
    createdAt: '2026-11-29T12:00:00Z',
    ...overrides,
  }
}

describe('useVentasStore', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.restoreAllMocks()
  })

  it('loads catalogos and applies filters when fetching ventas', async () => {
    const cerveza = makeCervezaOption()
    const barril = makeBarrilStock()
    const venta = makeVenta()

    const cervezasSpy = vi.spyOn(ventasApi, 'listCervezasActivas').mockResolvedValue([cerveza])
    const barrilesSpy = vi.spyOn(ventasApi, 'listBarrilesStock').mockResolvedValue([barril])
    const listSpy = vi.spyOn(ventasApi, 'listVentas').mockResolvedValue([venta])

    const store = useVentasStore()
    await store.fetchCatalogos()
    await store.fetchVentas({
      cervezaId: 1,
      tipoVenta: 'GRANEL',
      estado: 'ACTIVA',
      desde: ' 2026-11-01 ',
      hasta: '2026-11-30',
    })

    expect(cervezasSpy).toHaveBeenCalledTimes(1)
    expect(barrilesSpy).toHaveBeenCalledTimes(1)
    expect(store.cervezasActivas).toEqual([cerveza])
    expect(store.barrilesStock).toEqual([barril])
    expect(listSpy).toHaveBeenCalledWith({
      cervezaId: 1,
      tipoVenta: 'GRANEL',
      estado: 'ACTIVA',
      desde: '2026-11-01',
      hasta: '2026-11-30',
    })
    expect(store.items).toEqual([venta])
    expect(store.loading).toBe(false)
    expect(store.error).toBeNull()

    await store.resetFilters()
    expect(store.filters).toEqual({})
    expect(listSpy).toHaveBeenLastCalledWith({})
  })

  it('registers GRANEL venta and refreshes items, cervezasActivas and barrilesStock', async () => {
    const created = makeVenta({
      id: 20,
      tipoVenta: 'GRANEL',
      litros: 30,
      precioUnitario: 2800,
      precioTotal: 84000,
    })

    const createSpy = vi.spyOn(ventasApi, 'createVenta').mockResolvedValue(created)
    const listVentasSpy = vi.spyOn(ventasApi, 'listVentas').mockResolvedValue([created])
    const listCervezasSpy = vi
      .spyOn(ventasApi, 'listCervezasActivas')
      .mockResolvedValue([makeCervezaOption({ stockLitros: 90 })])
    const listBarrilesSpy = vi
      .spyOn(ventasApi, 'listBarrilesStock')
      .mockResolvedValue([makeBarrilStock()])

    const store = useVentasStore()
    const result = await store.registrarVenta({
      cervezaId: 1,
      tipoVenta: 'GRANEL',
      litros: 30,
      precioUnitario: 2800,
      precioTotal: 84000,
      observacion: 'Venta directa',
    })

    expect(createSpy).toHaveBeenCalledWith({
      cervezaId: 1,
      tipoVenta: 'GRANEL',
      litros: 30,
      precioUnitario: 2800,
      precioTotal: 84000,
      observacion: 'Venta directa',
    })
    expect(result).toEqual(created)
    expect(listVentasSpy).toHaveBeenCalledTimes(1)
    expect(listCervezasSpy).toHaveBeenCalledTimes(1)
    expect(listBarrilesSpy).toHaveBeenCalledTimes(1)
    expect(store.items).toEqual([created])
    expect(store.cervezasActivas[0]?.stockLitros).toBe(90)
  })

  it('registers BARRIL venta and refreshes items, cervezasActivas and barrilesStock', async () => {
    const created = makeVenta({
      id: 21,
      tipoVenta: 'BARRIL',
      barrilStockId: 5,
      capacidadBarrilLitros: 30,
      cantidadBarriles: 2,
      litros: 60,
      precioUnitario: 65000,
      precioTotal: 130000,
      observacion: 'Despacho bar',
    })

    const createSpy = vi.spyOn(ventasApi, 'createVenta').mockResolvedValue(created)
    const listVentasSpy = vi.spyOn(ventasApi, 'listVentas').mockResolvedValue([created])
    const listCervezasSpy = vi
      .spyOn(ventasApi, 'listCervezasActivas')
      .mockResolvedValue([makeCervezaOption()])
    const listBarrilesSpy = vi
      .spyOn(ventasApi, 'listBarrilesStock')
      .mockResolvedValue([makeBarrilStock({ cantidadLlenos: 2, litrosEquivalentes: 60 })])

    const store = useVentasStore()
    const result = await store.registrarVenta({
      cervezaId: 1,
      tipoVenta: 'BARRIL',
      capacidadBarrilLitros: 30,
      cantidadBarriles: 2,
      precioUnitario: 65000,
      precioTotal: 130000,
      observacion: 'Despacho bar',
    })

    expect(createSpy).toHaveBeenCalledWith({
      cervezaId: 1,
      tipoVenta: 'BARRIL',
      capacidadBarrilLitros: 30,
      cantidadBarriles: 2,
      precioUnitario: 65000,
      precioTotal: 130000,
      observacion: 'Despacho bar',
    })
    expect(result).toEqual(created)
    expect(listVentasSpy).toHaveBeenCalledTimes(1)
    expect(listCervezasSpy).toHaveBeenCalledTimes(1)
    expect(listBarrilesSpy).toHaveBeenCalledTimes(1)
    expect(store.barrilesStock[0]?.cantidadLlenos).toBe(2)
  })

  it('captures HTTP 409 Conflict when stock is insufficient on venta registration', async () => {
    const conflictError = new ApiError('Conflicto', 409, {
      title: 'Stock insuficiente',
      status: 409,
      detail: 'Barriles llenos insuficientes para Golden Ale (30 L): disponibles 1, solicitados 3.',
    })
    vi.spyOn(ventasApi, 'createVenta').mockRejectedValue(conflictError)

    const store = useVentasStore()
    const result = await store.registrarVenta({
      cervezaId: 1,
      tipoVenta: 'BARRIL',
      capacidadBarrilLitros: 30,
      cantidadBarriles: 3,
      precioUnitario: 60000,
      precioTotal: 180000,
    })

    expect(result).toBeNull()
    expect(store.error).toBe(
      'Barriles llenos insuficientes para Golden Ale (30 L): disponibles 1, solicitados 3.',
    )
    expect(store.fieldErrors).toEqual({})
    expect(store.saving).toBe(false)
  })

  it('annuls venta and refreshes items, cervezasActivas and barrilesStock', async () => {
    const activa = makeVenta({ id: 30, estado: 'ACTIVA' })
    const anulada = makeVenta({
      id: 30,
      estado: 'ANULADA',
      anuladaEn: '2026-11-29T14:00:00Z',
      motivoAnulacion: 'Pedido cancelado',
    })

    vi.spyOn(ventasApi, 'listVentas')
      .mockResolvedValueOnce([activa])
      .mockResolvedValueOnce([anulada])
    vi.spyOn(ventasApi, 'listCervezasActivas').mockResolvedValue([
      makeCervezaOption({ stockLitros: 145 }),
    ])
    vi.spyOn(ventasApi, 'listBarrilesStock').mockResolvedValue([makeBarrilStock()])
    const anularSpy = vi.spyOn(ventasApi, 'anularVenta').mockResolvedValue(anulada)

    const store = useVentasStore()
    await store.fetchVentas()

    const result = await store.anularVenta(30, { motivo: 'Pedido cancelado' })

    expect(anularSpy).toHaveBeenCalledWith(30, { motivo: 'Pedido cancelado' })
    expect(result).toEqual(anulada)
    expect(store.items).toEqual([anulada])
    expect(store.cervezasActivas[0]?.stockLitros).toBe(145)
  })

  it('captures HTTP 400 validation ProblemDetail and clears errors with clearErrors', async () => {
    const validationError = new ApiError('Solicitud inválida', 400, {
      title: 'Solicitud inválida',
      status: 400,
      detail: 'Revisa los campos de la venta',
      errors: {
        litros: 'Debe ser mayor que 0',
        precioTotal: 'Debe ser mayor o igual a 0',
      },
    })
    vi.spyOn(ventasApi, 'createVenta').mockRejectedValue(validationError)

    const store = useVentasStore()
    const result = await store.registrarVenta({
      cervezaId: 1,
      tipoVenta: 'GRANEL',
      litros: 0,
      precioUnitario: 1000,
      precioTotal: -5,
    })

    expect(result).toBeNull()
    expect(store.error).toBe('Revisa los campos de la venta')
    expect(store.fieldErrors).toEqual({
      litros: 'Debe ser mayor que 0',
      precioTotal: 'Debe ser mayor o igual a 0',
    })

    store.clearErrors()
    expect(store.error).toBeNull()
    expect(store.fieldErrors).toEqual({})
  })
})
