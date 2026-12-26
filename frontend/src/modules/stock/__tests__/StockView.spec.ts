import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { ApiError } from '@/api/client'
import * as stockApi from '../api'
import type {
  StockBarrilItem,
  StockCervezaItem,
  StockGlobal,
  StockInsumoItem,
} from '../types'
import StockView from '../views/StockView.vue'

function makeInsumo(overrides: Partial<StockInsumoItem> = {}): StockInsumoItem {
  return {
    id: 1,
    nombre: 'Malta Pilsen',
    unidadMedida: 'kg',
    stockActual: 45,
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
    stockLitros: 120,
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

function mountView() {
  return mount(StockView, {
    global: {
      plugins: [createPinia()],
    },
  })
}

describe('StockView', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.restoreAllMocks()
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('renders the three read-only stock sections in es-CL format without manual adjustment forms or excluded domain terms', async () => {
    vi.spyOn(stockApi, 'getStockGlobal').mockResolvedValue(
      makeStockGlobal({
        insumos: [
          makeInsumo({
            id: 1,
            nombre: 'Lúpulo Citra',
            unidadMedida: 'g',
            stockActual: 50,
            stockMinimo: 100,
            activo: true,
            enAlerta: true,
          }),
          makeInsumo({
            id: 2,
            nombre: 'Malta Pale',
            unidadMedida: 'kg',
            stockActual: 80,
            stockMinimo: 20,
            activo: true,
            enAlerta: false,
          }),
        ],
        cervezas: [
          makeCerveza({
            id: 10,
            nombre: 'Murken IPA',
            estilo: 'American IPA',
            stockLitros: 185.5,
            activo: true,
          }),
        ],
        barriles: [
          makeBarril({
            id: 20,
            cervezaId: 10,
            cervezaNombre: 'Murken IPA',
            capacidadLitros: 20,
            cantidadLlenos: 3,
            litrosEquivalentes: 60,
          }),
          makeBarril({
            id: 21,
            cervezaId: 10,
            cervezaNombre: 'Murken IPA',
            capacidadLitros: 50,
            cantidadLlenos: 2,
            litrosEquivalentes: 100,
          }),
        ],
      }),
    )

    const wrapper = mountView()
    await flushPromises()

    expect(wrapper.find('[data-testid="readonly-badge"]').exists()).toBe(false)
    expect(wrapper.text()).not.toContain('Solo lectura')

    expect(wrapper.get('[data-testid="kpi-insumos-alerta"]').text()).toContain('1 bajo mínimo')
    expect(wrapper.get('[data-testid="kpi-litros-granel"]').text()).toContain('185,5 L')
    expect(wrapper.get('[data-testid="kpi-total-barriles"]').text()).toBe('5')
    expect(wrapper.get('[data-testid="kpi-litros-barriles"]').text()).toContain('160 L en total')

    const insumosTable = wrapper.get('[data-testid="insumos-table"]')
    expect(insumosTable.text()).toContain('Lúpulo Citra')
    expect(insumosTable.text()).toContain('50')
    expect(insumosTable.text()).toContain('100')
    expect(wrapper.get('[data-testid="insumo-alerta-badge-1"]').text()).toBe('Bajo mínimo')
    expect(wrapper.get('[data-testid="insumo-alerta-badge-1"]').classes()).toContain('bg-red-100')

    expect(insumosTable.text()).toContain('Malta Pale')
    expect(wrapper.get('[data-testid="insumo-alerta-badge-2"]').text()).toBe('Bien')
    expect(wrapper.get('[data-testid="insumo-alerta-badge-2"]').classes()).toContain('bg-emerald-100')

    const cervezasTable = wrapper.get('[data-testid="cervezas-table"]')
    expect(cervezasTable.text()).toContain('Murken IPA')
    expect(cervezasTable.text()).toContain('American IPA')
    expect(cervezasTable.text()).toContain('185,5 L')

    const barrilesTable = wrapper.get('[data-testid="barriles-table"]')
    expect(barrilesTable.text()).toContain('Murken IPA')
    expect(barrilesTable.text()).toContain('20 L')
    expect(barrilesTable.text()).toContain('60 L')
    expect(barrilesTable.text()).toContain('50 L')
    expect(barrilesTable.text()).toContain('100 L')

    // Verify strictly read-only: no forms, no manual stock adjustment buttons
    expect(wrapper.find('form').exists()).toBe(false)
    const buttonTexts = wrapper.findAll('button').map((b) => b.text().toLowerCase())
    expect(buttonTexts).toEqual(['actualizar', 'limpiar filtros'])

    const textLower = wrapper.text().toLowerCase()
    expect(textLower).not.toContain('ajustar stock')
    expect(textLower).not.toContain('bodega')
    expect(textLower).not.toContain('sucursal')
    expect(textLower).not.toContain('lote')
    expect(textLower).not.toContain('botella')
    expect(textLower).not.toContain('lata')
    expect(textLower).not.toContain('barril vacío')
    expect(textLower).not.toContain('dashboard')
  })

  it('debounces search input by 250ms, keeps existing tables mounted during reload, and filters cleanly', async () => {
    vi.useFakeTimers()

    let resolvePendingSearch!: (value: StockGlobal) => void
    const fetchSpy = vi
      .spyOn(stockApi, 'getStockGlobal')
      .mockResolvedValueOnce(makeStockGlobal())
      .mockResolvedValueOnce(
        makeStockGlobal({
          insumos: [
            makeInsumo({
              id: 5,
              nombre: 'Levadura US-05',
              stockActual: 1,
              stockMinimo: 4,
              enAlerta: true,
            }),
          ],
          cervezas: [],
          barriles: [],
        }),
      )
      .mockImplementationOnce(
        () =>
          new Promise<StockGlobal>((resolve) => {
            resolvePendingSearch = resolve
          }),
      )
      .mockResolvedValueOnce(
        makeStockGlobal({
          barriles: [
            makeBarril({
              id: 7,
              cervezaNombre: 'Murken Stout',
              capacidadLitros: 30,
              cantidadLlenos: 2,
              litrosEquivalentes: 60,
            }),
          ],
        }),
      )
      .mockResolvedValueOnce(makeStockGlobal())

    const wrapper = mountView()
    await flushPromises()
    expect(fetchSpy).toHaveBeenCalledTimes(1)

    await wrapper.get('[data-testid="filter-solo-alerta"]').setValue(true)
    await flushPromises()
    expect(fetchSpy).toHaveBeenLastCalledWith(
      {
        soloEnAlerta: true,
        soloActivos: false,
        capacidadLitros: null,
        q: '',
      },
      expect.any(AbortSignal),
    )
    expect(wrapper.get('[data-testid="insumos-table"]').text()).toContain('Levadura US-05')

    // Rapid typing consolidates into a single debounced call after 250ms
    await wrapper.get('[data-testid="filter-q"]').setValue('Ma')
    await wrapper.get('[data-testid="filter-q"]').setValue('Malta')
    expect(fetchSpy).toHaveBeenCalledTimes(2)

    vi.advanceTimersByTime(249)
    expect(fetchSpy).toHaveBeenCalledTimes(2)

    vi.advanceTimersByTime(1)
    await flushPromises()
    expect(fetchSpy).toHaveBeenCalledTimes(3)
    expect(fetchSpy).toHaveBeenLastCalledWith(
      {
        soloEnAlerta: true,
        soloActivos: false,
        capacidadLitros: null,
        q: 'Malta',
      },
      expect.any(AbortSignal),
    )

    // While loading with existing rows, table stays mounted without unmounting
    expect(wrapper.find('[data-testid="insumos-table"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="stock-loading"]').exists()).toBe(false)

    resolvePendingSearch(makeStockGlobal())
    await flushPromises()

    await wrapper.get('[data-testid="filter-capacidad"]').setValue('30')
    await flushPromises()
    expect(fetchSpy).toHaveBeenLastCalledWith(
      {
        soloEnAlerta: true,
        soloActivos: false,
        capacidadLitros: 30,
        q: 'Malta',
      },
      expect.any(AbortSignal),
    )
    expect(wrapper.get('[data-testid="barriles-table"]').text()).toContain('Murken Stout')

    await wrapper.get('[data-testid="clear-filters-btn"]').trigger('click')
    await flushPromises()
    expect(fetchSpy).toHaveBeenLastCalledWith(
      {
        soloEnAlerta: false,
        soloActivos: false,
        capacidadLitros: null,
        q: '',
      },
      expect.any(AbortSignal),
    )
    expect((wrapper.get('[data-testid="filter-q"]').element as HTMLInputElement).value).toBe('')
    expect((wrapper.get('[data-testid="filter-solo-alerta"]').element as HTMLInputElement).checked).toBe(
      false,
    )
    expect((wrapper.get('[data-testid="filter-capacidad"]').element as HTMLSelectElement).value).toBe('')
  })

  it('displays ProblemDetail error banner when API request fails', async () => {
    vi.spyOn(stockApi, 'getStockGlobal').mockRejectedValue(
      new ApiError('Error', 500, {
        title: 'Error de consulta',
        status: 500,
        detail: 'No fue posible consultar el stock global',
      }),
    )

    const wrapper = mountView()
    await flushPromises()

    expect(wrapper.get('[data-testid="page-error"]').text()).toBe(
      'No fue posible consultar el stock global',
    )
  })
})
