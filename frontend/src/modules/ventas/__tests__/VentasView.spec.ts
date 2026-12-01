import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { ApiError } from '@/api/client'
import { useToastStore } from '@/stores/toast'
import * as ventasApi from '../api'
import type { BarrilStockOption, CervezaVentaOption, Venta } from '../types'
import VentasView from '../views/VentasView.vue'

function makeCervezaOption(overrides: Partial<CervezaVentaOption> = {}): CervezaVentaOption {
  return {
    id: 1,
    nombre: 'Golden Ale',
    estilo: 'Blonde Ale',
    stockLitros: 150,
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

function mountView() {
  return mount(VentasView, {
    global: {
      plugins: [createPinia()],
    },
  })
}

describe('VentasView', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.restoreAllMocks()
  })

  it('switches between GRANEL and BARRIL modalities with closed 20/30/50 L capacities and es-CL stock info', async () => {
    vi.spyOn(ventasApi, 'listCervezasActivas').mockResolvedValue([
      makeCervezaOption({ id: 1, nombre: 'Golden Ale', stockLitros: 150 }),
    ])
    vi.spyOn(ventasApi, 'listBarrilesStock').mockResolvedValue([
      makeBarrilStock({ id: 5, cervezaId: 1, capacidadLitros: 30, cantidadLlenos: 4 }),
      makeBarrilStock({ id: 6, cervezaId: 1, capacidadLitros: 50, cantidadLlenos: 2 }),
    ])
    vi.spyOn(ventasApi, 'listVentas').mockResolvedValue([])

    const wrapper = mountView()
    await flushPromises()

    // Starts in GRANEL mode
    expect(wrapper.find('[data-testid="input-litros"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="select-capacidad"]').exists()).toBe(false)
    expect(wrapper.find('[data-testid="input-cantidad-barriles"]').exists()).toBe(false)

    await wrapper.get('[data-testid="select-cerveza"]').setValue('1')
    expect(wrapper.get('[data-testid="disponible-granel"]').text()).toBe('150 L')

    // Switch to BARRIL mode
    await wrapper.get('[data-testid="mode-barril"]').trigger('click')
    expect(wrapper.find('[data-testid="input-litros"]').exists()).toBe(false)
    expect(wrapper.find('[data-testid="select-capacidad"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="input-cantidad-barriles"]').exists()).toBe(true)

    const capacityOptions = wrapper
      .findAll('[data-testid="select-capacidad"] option')
      .map((opt) => opt.text())
    expect(capacityOptions).toEqual(['20 L', '30 L', '50 L'])

    await wrapper.get('[data-testid="select-capacidad"]').setValue('30')
    await wrapper.get('[data-testid="input-cantidad-barriles"]').setValue('2')
    expect(wrapper.get('[data-testid="disponible-barriles"]').text()).toBe('4 barril(es)')
    expect(wrapper.get('[data-testid="litros-equivalentes"]').text()).toBe('60 L')
    expect(wrapper.get('[data-testid="stock-estado-badge"]').text()).toContain('Alcanza')

    await wrapper.get('[data-testid="select-capacidad"]').setValue('50')
    await wrapper.get('[data-testid="input-cantidad-barriles"]').setValue('3')
    expect(wrapper.get('[data-testid="disponible-barriles"]').text()).toBe('2 barril(es)')
    expect(wrapper.get('[data-testid="litros-equivalentes"]').text()).toBe('150 L')
    expect(wrapper.get('[data-testid="stock-estado-badge"]').text()).toContain('No alcanza')
  })

  it('performs bidirectional assisted calculation between precioUnitario and precioTotal in both modes', async () => {
    vi.spyOn(ventasApi, 'listCervezasActivas').mockResolvedValue([makeCervezaOption()])
    vi.spyOn(ventasApi, 'listBarrilesStock').mockResolvedValue([makeBarrilStock()])
    vi.spyOn(ventasApi, 'listVentas').mockResolvedValue([])

    const wrapper = mountView()
    await flushPromises()

    const litrosInput = wrapper.get('[data-testid="input-litros"]')
    const unitarioInput = wrapper.get('[data-testid="input-precio-unitario"]')
    const totalInput = wrapper.get('[data-testid="input-precio-total"]')

    // GRANEL: litros * precioUnitario
    await litrosInput.setValue('10')
    await unitarioInput.setValue('2500')
    expect((totalInput.element as HTMLInputElement).value).toBe('25000')

    // Fine adjustment on precioTotal recalculates precioUnitario without overwriting precioTotal
    await totalInput.setValue('25003')
    expect((totalInput.element as HTMLInputElement).value).toBe('25003')
    expect((unitarioInput.element as HTMLInputElement).value).toBe('2500.3')

    // Switch to BARRIL: cantidadBarriles * precioUnitario
    await wrapper.get('[data-testid="mode-barril"]').trigger('click')
    const barrilesInput = wrapper.get('[data-testid="input-cantidad-barriles"]')
    await barrilesInput.setValue('3')
    await unitarioInput.setValue('60000')
    expect((totalInput.element as HTMLInputElement).value).toBe('180000')

    await totalInput.setValue('181000')
    expect((totalInput.element as HTMLInputElement).value).toBe('181000')
    expect((unitarioInput.element as HTMLInputElement).value).toBe('60333.33')
  })

  it('submits a GRANEL venta successfully, emits toast and renders es-CL values in history', async () => {
    vi.spyOn(ventasApi, 'listCervezasActivas')
      .mockResolvedValueOnce([makeCervezaOption({ id: 1, stockLitros: 150 })])
      .mockResolvedValueOnce([makeCervezaOption({ id: 1, stockLitros: 125 })])
    vi.spyOn(ventasApi, 'listBarrilesStock').mockResolvedValue([])

    const created = makeVenta({
      id: 41,
      tipoVenta: 'GRANEL',
      litros: 25,
      precioUnitario: 3000,
      precioTotal: 75000,
      observacion: 'Sala de ventas',
    })

    vi.spyOn(ventasApi, 'listVentas')
      .mockResolvedValueOnce([])
      .mockResolvedValueOnce([created])
    const createSpy = vi.spyOn(ventasApi, 'createVenta').mockResolvedValue(created)

    const wrapper = mountView()
    await flushPromises()
    const toastStore = useToastStore()

    await wrapper.get('[data-testid="select-cerveza"]').setValue('1')
    await wrapper.get('[data-testid="input-litros"]').setValue('25')
    await wrapper.get('[data-testid="input-precio-unitario"]').setValue('3000')
    await wrapper.get('[data-testid="input-observacion"]').setValue('Sala de ventas')
    await wrapper.get('form').trigger('submit')
    await flushPromises()

    expect(createSpy).toHaveBeenCalledWith({
      cervezaId: 1,
      tipoVenta: 'GRANEL',
      litros: 25,
      precioUnitario: 3000,
      precioTotal: 75000,
      observacion: 'Sala de ventas',
    })
    expect(wrapper.find('[data-testid="create-success"]').exists()).toBe(false)
    expect(toastStore.toasts.some((t) => t.type === 'success' && t.message.includes('Venta #41'))).toBe(true)
    expect(wrapper.get('[data-testid="venta-row-41"]').text()).toContain('Por litros')
    expect(wrapper.get('[data-testid="venta-row-41"]').text()).toContain('25 L')
    expect(wrapper.get('[data-testid="venta-row-41"]').text()).toContain('$3.000')
    expect(wrapper.get('[data-testid="venta-row-41"]').text()).toContain('$75.000')
  })

  it('submits a BARRIL venta successfully and renders barril details in history', async () => {
    vi.spyOn(ventasApi, 'listCervezasActivas').mockResolvedValue([makeCervezaOption()])
    vi.spyOn(ventasApi, 'listBarrilesStock')
      .mockResolvedValueOnce([makeBarrilStock({ capacidadLitros: 50, cantidadLlenos: 4 })])
      .mockResolvedValueOnce([makeBarrilStock({ capacidadLitros: 50, cantidadLlenos: 2 })])

    const created = makeVenta({
      id: 42,
      tipoVenta: 'BARRIL',
      barrilStockId: 5,
      capacidadBarrilLitros: 50,
      cantidadBarriles: 2,
      litros: 100,
      precioUnitario: 95000,
      precioTotal: 190000,
      observacion: 'Evento taproom',
    })

    vi.spyOn(ventasApi, 'listVentas')
      .mockResolvedValueOnce([])
      .mockResolvedValueOnce([created])
    const createSpy = vi.spyOn(ventasApi, 'createVenta').mockResolvedValue(created)

    const wrapper = mountView()
    await flushPromises()
    const toastStore = useToastStore()

    await wrapper.get('[data-testid="mode-barril"]').trigger('click')
    await wrapper.get('[data-testid="select-cerveza"]').setValue('1')
    await wrapper.get('[data-testid="select-capacidad"]').setValue('50')
    await wrapper.get('[data-testid="input-cantidad-barriles"]').setValue('2')
    await wrapper.get('[data-testid="input-precio-unitario"]').setValue('95000')
    await wrapper.get('[data-testid="input-observacion"]').setValue('Evento taproom')
    await wrapper.get('form').trigger('submit')
    await flushPromises()

    expect(createSpy).toHaveBeenCalledWith({
      cervezaId: 1,
      tipoVenta: 'BARRIL',
      capacidadBarrilLitros: 50,
      cantidadBarriles: 2,
      precioUnitario: 95000,
      precioTotal: 190000,
      observacion: 'Evento taproom',
    })
    expect(wrapper.find('[data-testid="create-success"]').exists()).toBe(false)
    expect(toastStore.toasts.some((t) => t.type === 'success' && t.message.includes('2 barril(es) de 50 L'))).toBe(true)
    expect(wrapper.get('[data-testid="venta-row-42"]').text()).toContain('Barril 50 L')
    expect(wrapper.get('[data-testid="venta-row-42"]').text()).toContain('2 barril(es) · 100 L')
    expect(wrapper.get('[data-testid="venta-row-42"]').text()).toContain('$190.000')
  })

  it('displays clear HTTP 409 error when stock is insufficient on submit', async () => {
    vi.spyOn(ventasApi, 'listCervezasActivas').mockResolvedValue([
      makeCervezaOption({ id: 1, stockLitros: 10 }),
    ])
    vi.spyOn(ventasApi, 'listBarrilesStock').mockResolvedValue([])
    vi.spyOn(ventasApi, 'listVentas').mockResolvedValue([])

    const conflictError = new ApiError('Conflicto', 409, {
      title: 'Stock insuficiente',
      status: 409,
      detail: 'Litros a granel insuficientes para Golden Ale: disponibles 10.000 L, solicitados 40.000 L.',
    })
    vi.spyOn(ventasApi, 'createVenta').mockRejectedValue(conflictError)

    const wrapper = mountView()
    await flushPromises()

    await wrapper.get('[data-testid="select-cerveza"]').setValue('1')
    await wrapper.get('[data-testid="input-litros"]').setValue('40')
    await wrapper.get('[data-testid="input-precio-unitario"]').setValue('3000')
    await wrapper.get('form').trigger('submit')
    await flushPromises()

    expect(wrapper.get('[data-testid="form-error"]').text()).toBe(
      'Litros a granel insuficientes para Golden Ale: disponibles 10.000 L, solicitados 40.000 L.',
    )
  })

  it('filters ventas history and clears filters', async () => {
    vi.spyOn(ventasApi, 'listCervezasActivas').mockResolvedValue([
      makeCervezaOption({ id: 1, nombre: 'Golden Ale' }),
      makeCervezaOption({ id: 2, nombre: 'Stout Austral' }),
    ])
    vi.spyOn(ventasApi, 'listBarrilesStock').mockResolvedValue([])
    const listSpy = vi.spyOn(ventasApi, 'listVentas').mockResolvedValue([makeVenta()])

    const wrapper = mountView()
    await flushPromises()

    await wrapper.get('[data-testid="filter-cerveza"]').setValue('2')
    await flushPromises()
    expect(listSpy).toHaveBeenLastCalledWith({ cervezaId: 2 })

    await wrapper.get('[data-testid="filter-tipo"]').setValue('BARRIL')
    await flushPromises()
    expect(listSpy).toHaveBeenLastCalledWith({ cervezaId: 2, tipoVenta: 'BARRIL' })

    await wrapper.get('[data-testid="filter-estado"]').setValue('ACTIVA')
    await flushPromises()
    expect(listSpy).toHaveBeenLastCalledWith({
      cervezaId: 2,
      tipoVenta: 'BARRIL',
      estado: 'ACTIVA',
    })

    await wrapper.get('[data-testid="filter-desde"]').setValue('2026-11-01')
    await wrapper.get('[data-testid="filter-hasta"]').setValue('2026-11-30')
    await flushPromises()
    expect(listSpy).toHaveBeenLastCalledWith({
      cervezaId: 2,
      tipoVenta: 'BARRIL',
      estado: 'ACTIVA',
      desde: '2026-11-01',
      hasta: '2026-11-30',
    })

    await wrapper.get('[data-testid="clear-filters-btn"]').trigger('click')
    await flushPromises()
    expect(listSpy).toHaveBeenLastCalledWith({})
  })

  it('annuls an active venta with required motivo, emits toast and handles HTTP 409 in modal', async () => {
    const activa = makeVenta({
      id: 15,
      tipoVenta: 'BARRIL',
      barrilStockId: 5,
      capacidadBarrilLitros: 30,
      cantidadBarriles: 1,
      litros: 30,
      estado: 'ACTIVA',
    })
    const anulada = makeVenta({
      id: 15,
      tipoVenta: 'BARRIL',
      barrilStockId: 5,
      capacidadBarrilLitros: 30,
      cantidadBarriles: 1,
      litros: 30,
      estado: 'ANULADA',
      anuladaEn: '2026-11-29T15:00:00Z',
      motivoAnulacion: 'Cliente canceló retiro',
    })

    vi.spyOn(ventasApi, 'listCervezasActivas').mockResolvedValue([makeCervezaOption()])
    vi.spyOn(ventasApi, 'listBarrilesStock').mockResolvedValue([makeBarrilStock()])
    vi.spyOn(ventasApi, 'listVentas')
      .mockResolvedValueOnce([activa])
      .mockResolvedValueOnce([anulada])

    const anularSpy = vi
      .spyOn(ventasApi, 'anularVenta')
      .mockRejectedValueOnce(
        new ApiError('Conflicto', 409, {
          title: 'Venta ya anulada',
          status: 409,
          detail: 'La venta ya se encuentra anulada.',
        }),
      )
      .mockResolvedValueOnce(anulada)

    const wrapper = mountView()
    await flushPromises()
    const toastStore = useToastStore()

    await wrapper.get('[data-testid="anular-btn-15"]').trigger('click')
    expect(wrapper.find('[data-testid="anular-modal"]').exists()).toBe(true)
    expect(wrapper.get('[data-testid="anular-modal"]').text()).toContain('Se repondrá esta venta en tu inventario')
    expect(wrapper.get('[data-testid="anular-modal"]').text().toLowerCase()).not.toContain('kardex')
    expect(wrapper.get('[data-testid="anular-modal"]').text().toLowerCase()).not.toContain('devolución')

    // Requires motivo client-side
    await wrapper.get('[data-testid="anular-modal"] form').trigger('submit')
    await flushPromises()
    expect(anularSpy).not.toHaveBeenCalled()
    expect(wrapper.get('[data-testid="error-motivo"]').text()).toContain('obligatorio')

    // First submit returns 409 and keeps modal open
    await wrapper.get('[data-testid="input-motivo"]').setValue('Cliente canceló retiro')
    await wrapper.get('[data-testid="anular-modal"] form').trigger('submit')
    await flushPromises()

    expect(wrapper.find('[data-testid="anular-modal"]').exists()).toBe(true)
    expect(wrapper.get('[data-testid="anular-modal-error"]').text()).toBe(
      'La venta ya se encuentra anulada.',
    )

    // Second submit succeeds
    await wrapper.get('[data-testid="anular-modal"] form').trigger('submit')
    await flushPromises()

    expect(anularSpy).toHaveBeenLastCalledWith(15, { motivo: 'Cliente canceló retiro' })
    expect(toastStore.toasts.some((t) => t.type === 'success' && t.message.includes('Venta #15'))).toBe(true)
    expect(wrapper.find('[data-testid="anular-modal"]').exists()).toBe(false)
    expect(wrapper.get('[data-testid="estado-badge-15"]').text()).toBe('Anulada')
    expect(wrapper.get('[data-testid="venta-row-15"]').text()).toContain('Cliente canceló retiro')
    expect(wrapper.find('[data-testid="anular-btn-15"]').exists()).toBe(false)
  })
})
