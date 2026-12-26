import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { ApiError } from '@/api/client'
import * as kardexApi from '../api'
import type { KardexMovimiento, KardexPageResponse } from '../types'
import KardexView from '../views/KardexView.vue'

function makeMovimiento(overrides: Partial<KardexMovimiento> = {}): KardexMovimiento {
  return {
    id: 1,
    fecha: '2026-11-29T14:30:00Z',
    itemTipo: 'INSUMO',
    insumoId: 10,
    cervezaId: null,
    barrilStockId: null,
    capacidadBarrilLitros: null,
    itemNombre: 'Malta Pilsen',
    unidadMedida: 'kg',
    tipoMovimiento: 'ENTRADA',
    origenTipo: 'COMPRA',
    origenId: 4,
    cantidad: 50,
    saldoResultante: 50,
    descripcion: 'Ingreso por compra',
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

function mountView() {
  return mount(KardexView, {
    global: {
      plugins: [createPinia()],
    },
  })
}

describe('KardexView', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.restoreAllMocks()
  })

  it('renders paginated read-only movements table with readable labels and es-CL formatting', async () => {
    vi.spyOn(kardexApi, 'fetchKardexPage').mockResolvedValue(
      makePageResponse({
        content: [
          makeMovimiento({
            id: 1,
            itemNombre: 'Malta Pilsen',
            itemTipo: 'INSUMO',
            unidadMedida: 'kg',
            tipoMovimiento: 'ENTRADA',
            origenTipo: 'COMPRA',
            origenId: 12,
            cantidad: 25,
            saldoResultante: 45,
            descripcion: 'Compra #12',
          }),
          makeMovimiento({
            id: 2,
            itemNombre: 'Amber Ale 30 L',
            itemTipo: 'BARRIL',
            insumoId: null,
            barrilStockId: 3,
            capacidadBarrilLitros: 30,
            unidadMedida: 'barril',
            tipoMovimiento: 'SALIDA',
            origenTipo: 'ANULACION_EMBARRILADO',
            origenId: 19,
            cantidad: 2,
            saldoResultante: 8,
            descripcion: null,
          }),
        ],
        page: 0,
        size: 25,
        totalElements: 2,
        totalPages: 1,
        first: true,
        last: true,
      }),
    )

    const wrapper = mountView()
    await flushPromises()

    expect(wrapper.find('[data-testid="readonly-badge"]').exists()).toBe(false)
    expect(wrapper.text()).not.toContain('Solo lectura')
    expect(wrapper.text().toLowerCase()).not.toContain('kardex')

    const tableText = wrapper.get('[data-testid="kardex-table"]').text()
    expect(tableText).toContain('Malta Pilsen')
    expect(tableText).toContain('25')
    expect(tableText).toContain('45')
    expect(tableText).toContain('Compra #12')
    expect(wrapper.get('[data-testid="item-tipo-badge-1"]').text()).toBe('Insumo')
    expect(wrapper.get('[data-testid="movimiento-badge-1"]').text()).toBe('Entrada')
    expect(wrapper.get('[data-testid="movimiento-badge-1"]').classes()).toContain('bg-emerald-100')

    expect(tableText).toContain('Amber Ale 30 L')
    expect(tableText).toContain('Anulación embarrilado')
    expect(tableText).toContain('#19')
    expect(wrapper.get('[data-testid="item-tipo-badge-2"]').text()).toBe('Barril')
    expect(wrapper.get('[data-testid="movimiento-badge-2"]').text()).toBe('Salida')
    expect(wrapper.get('[data-testid="movimiento-badge-2"]').classes()).toContain('bg-red-100')
    expect(wrapper.get('[data-testid="page-indicator"]').text()).toBe('Página 1 de 1')
    expect(wrapper.get('[data-testid="total-elements"]').text()).toContain('2')

    const textLower = wrapper.text().toLowerCase()
    expect(wrapper.find('form').exists()).toBe(false)
    expect(textLower).not.toContain('nuevo movimiento')
    expect(textLower).not.toContain('editar')
    expect(textLower).not.toContain('eliminar')
    expect(textLower).not.toContain('bodega')
    expect(textLower).not.toContain('sucursal')
    expect(textLower).not.toContain('lote')
  })

  it('filters by origenTipo=PRODUCCION querying page 0 and size 25', async () => {
    const fetchSpy = vi.spyOn(kardexApi, 'fetchKardexPage').mockResolvedValue(
      makePageResponse({
        content: [
          makeMovimiento({
            id: 9,
            itemTipo: 'CERVEZA',
            insumoId: null,
            cervezaId: 2,
            itemNombre: 'Murken IPA',
            unidadMedida: 'L',
            tipoMovimiento: 'ENTRADA',
            origenTipo: 'PRODUCCION',
            origenId: 7,
            cantidad: 150,
            saldoResultante: 150,
            descripcion: 'Cocción Amber Ale',
          }),
        ],
      }),
    )

    const wrapper = mountView()
    await flushPromises()
    expect(fetchSpy).toHaveBeenCalledWith({}, 0, 25, expect.any(AbortSignal))

    await wrapper.get('[data-testid="filter-origen-tipo"]').setValue('PRODUCCION')
    await flushPromises()

    expect(fetchSpy).toHaveBeenLastCalledWith({ origenTipo: 'PRODUCCION' }, 0, 25, expect.any(AbortSignal))
    expect(wrapper.get('[data-testid="kardex-table"]').text()).toContain('Producción')
    expect(wrapper.get('[data-testid="kardex-table"]').text()).toContain('#7')
    expect(wrapper.get('[data-testid="item-tipo-badge-9"]').text()).toBe('Cerveza')
  })

  it('applies itemTipo, tipoMovimiento, capacidadBarrilLitros, date range, and clear filters', async () => {
    const fetchSpy = vi.spyOn(kardexApi, 'fetchKardexPage').mockResolvedValue(makePageResponse())

    const wrapper = mountView()
    await flushPromises()

    await wrapper.get('[data-testid="filter-item-tipo"]').setValue('BARRIL')
    await flushPromises()
    expect(fetchSpy).toHaveBeenLastCalledWith({ itemTipo: 'BARRIL' }, 0, 25, expect.any(AbortSignal))

    await wrapper.get('[data-testid="filter-tipo-movimiento"]').setValue('SALIDA')
    await flushPromises()
    expect(fetchSpy).toHaveBeenLastCalledWith(
      { itemTipo: 'BARRIL', tipoMovimiento: 'SALIDA' },
      0,
      25,
      expect.any(AbortSignal),
    )

    await wrapper.get('[data-testid="filter-capacidad-barril"]').setValue('30')
    await flushPromises()
    expect(fetchSpy).toHaveBeenLastCalledWith(
      { itemTipo: 'BARRIL', tipoMovimiento: 'SALIDA', capacidadBarrilLitros: 30 },
      0,
      25,
      expect.any(AbortSignal),
    )

    await wrapper.get('[data-testid="filter-desde"]').setValue('2026-11-01')
    await flushPromises()
    expect(fetchSpy).toHaveBeenLastCalledWith(
      {
        itemTipo: 'BARRIL',
        tipoMovimiento: 'SALIDA',
        capacidadBarrilLitros: 30,
        desde: '2026-11-01',
      },
      0,
      25,
      expect.any(AbortSignal),
    )

    await wrapper.get('[data-testid="filter-hasta"]').setValue('2026-11-30')
    await flushPromises()
    expect(fetchSpy).toHaveBeenLastCalledWith(
      {
        itemTipo: 'BARRIL',
        tipoMovimiento: 'SALIDA',
        capacidadBarrilLitros: 30,
        desde: '2026-11-01',
        hasta: '2026-11-30',
      },
      0,
      25,
      expect.any(AbortSignal),
    )

    await wrapper.get('[data-testid="clear-filters-btn"]').trigger('click')
    await flushPromises()
    expect(fetchSpy).toHaveBeenLastCalledWith({}, 0, 25, expect.any(AbortSignal))
    expect((wrapper.get('[data-testid="filter-item-tipo"]').element as HTMLSelectElement).value).toBe('')
    expect((wrapper.get('[data-testid="filter-desde"]').element as HTMLInputElement).value).toBe('')
  })

  it('paginates forward and backward using Anterior and Siguiente buttons', async () => {
    const fetchSpy = vi
      .spyOn(kardexApi, 'fetchKardexPage')
      .mockResolvedValueOnce(
        makePageResponse({
          content: [makeMovimiento({ id: 1, itemNombre: 'Página 1 Item' })],
          page: 0,
          size: 25,
          totalElements: 30,
          totalPages: 2,
          first: true,
          last: false,
        }),
      )
      .mockResolvedValueOnce(
        makePageResponse({
          content: [makeMovimiento({ id: 26, itemNombre: 'Página 2 Item' })],
          page: 1,
          size: 25,
          totalElements: 30,
          totalPages: 2,
          first: false,
          last: true,
        }),
      )
      .mockResolvedValueOnce(
        makePageResponse({
          content: [makeMovimiento({ id: 1, itemNombre: 'Página 1 Item' })],
          page: 0,
          size: 25,
          totalElements: 30,
          totalPages: 2,
          first: true,
          last: false,
        }),
      )

    const wrapper = mountView()
    await flushPromises()

    expect(wrapper.get('[data-testid="page-indicator"]').text()).toBe('Página 1 de 2')
    expect((wrapper.get('[data-testid="prev-page-btn"]').element as HTMLButtonElement).disabled).toBe(true)
    expect((wrapper.get('[data-testid="next-page-btn"]').element as HTMLButtonElement).disabled).toBe(false)

    await wrapper.get('[data-testid="next-page-btn"]').trigger('click')
    await flushPromises()

    expect(fetchSpy).toHaveBeenLastCalledWith({}, 1, 25, expect.any(AbortSignal))
    expect(wrapper.get('[data-testid="page-indicator"]').text()).toBe('Página 2 de 2')
    expect(wrapper.get('[data-testid="kardex-table"]').text()).toContain('Página 2 Item')
    expect((wrapper.get('[data-testid="prev-page-btn"]').element as HTMLButtonElement).disabled).toBe(false)
    expect((wrapper.get('[data-testid="next-page-btn"]').element as HTMLButtonElement).disabled).toBe(true)

    await wrapper.get('[data-testid="prev-page-btn"]').trigger('click')
    await flushPromises()

    expect(fetchSpy).toHaveBeenLastCalledWith({}, 0, 25, expect.any(AbortSignal))
    expect(wrapper.get('[data-testid="page-indicator"]').text()).toBe('Página 1 de 2')
  })

  it('displays ProblemDetail error banner when backend fails', async () => {
    vi.spyOn(kardexApi, 'fetchKardexPage').mockRejectedValue(
      new ApiError('Error', 400, {
        title: 'Consulta inválida',
        status: 400,
        detail: 'Parámetro de fecha inválido',
      }),
    )

    const wrapper = mountView()
    await flushPromises()

    expect(wrapper.get('[data-testid="page-error"]').text()).toBe('Parámetro de fecha inválido')
  })
})
