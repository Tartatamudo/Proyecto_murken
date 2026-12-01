import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'
import { ApiError } from '@/api/client'
import { useToastStore } from '@/stores/toast'
import * as barrilesApi from '../api'
import type { BarrilStock, CervezaGranelOption, Embarrilado } from '../types'
import BarrilesView from '../views/BarrilesView.vue'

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

async function mountView() {
  const pinia = createPinia()
  setActivePinia(pinia)

  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/barriles', name: 'barriles', component: BarrilesView },
      { path: '/produccion', name: 'produccion', component: { template: '<div />' } },
    ],
  })
  await router.push('/barriles')
  await router.isReady()

  const wrapper = mount(BarrilesView, {
    global: {
      plugins: [pinia, router],
    },
  })

  return { wrapper, router }
}

describe('BarrilesView', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.restoreAllMocks()
  })

  it('lists global filled barrel stock in es-CL format and applies stock filters', async () => {
    vi.spyOn(barrilesApi, 'listCervezasActivas').mockResolvedValue([
      makeCervezaOption({ id: 1, nombre: 'Golden Ale' }),
      makeCervezaOption({ id: 2, nombre: 'Stout Austral', stockLitros: 80 }),
    ])
    const stockSpy = vi
      .spyOn(barrilesApi, 'listBarrilesStock')
      .mockResolvedValue([
        makeBarrilStock({ id: 5, cervezaId: 1, cervezaNombre: 'Golden Ale', capacidadLitros: 30, cantidadLlenos: 3, litrosEquivalentes: 90 }),
        makeBarrilStock({ id: 6, cervezaId: 2, cervezaNombre: 'Stout Austral', capacidadLitros: 20, cantidadLlenos: 2, litrosEquivalentes: 40 }),
      ])
    vi.spyOn(barrilesApi, 'listEmbarrilados').mockResolvedValue([])

    const { wrapper } = await mountView()
    await flushPromises()

    expect(wrapper.get('[data-testid="stock-row-5"]').text()).toContain('Golden Ale')
    expect(wrapper.get('[data-testid="stock-row-5"]').text()).toContain('30 L')
    expect(wrapper.get('[data-testid="stock-row-5"]').text()).toContain('3')
    expect(wrapper.get('[data-testid="stock-row-5"]').text()).toContain('90 L')
    expect(wrapper.get('[data-testid="stock-row-6"]').text()).toContain('Stout Austral')

    await wrapper.get('[data-testid="stock-filter-cerveza"]').setValue('2')
    await flushPromises()
    expect(stockSpy).toHaveBeenLastCalledWith({ cervezaId: 2 })

    await wrapper.get('[data-testid="stock-filter-capacidad"]').setValue('20')
    await flushPromises()
    expect(stockSpy).toHaveBeenLastCalledWith({ cervezaId: 2, capacidadLitros: 20 })

    await wrapper.get('[data-testid="stock-clear-filters-btn"]').trigger('click')
    await flushPromises()
    expect(stockSpy).toHaveBeenLastCalledWith({})
  })

  it('shows actionable empty stock state with direct link to /produccion', async () => {
    vi.spyOn(barrilesApi, 'listCervezasActivas').mockResolvedValue([])
    vi.spyOn(barrilesApi, 'listBarrilesStock').mockResolvedValue([])
    vi.spyOn(barrilesApi, 'listEmbarrilados').mockResolvedValue([])

    const { wrapper } = await mountView()
    await flushPromises()

    const emptyStock = wrapper.get('[data-testid="stock-empty"]')
    expect(emptyStock.get('[data-testid="stock-empty-produccion-link"]').attributes('href')).toBe(
      '/produccion',
    )
  })

  it('renders closed 20/30/50 L capacity selector and calculates required liters vs granel in real time', async () => {
    vi.spyOn(barrilesApi, 'listCervezasActivas').mockResolvedValue([
      makeCervezaOption({ id: 1, nombre: 'Golden Ale', stockLitros: 100 }),
    ])
    vi.spyOn(barrilesApi, 'listBarrilesStock').mockResolvedValue([])
    vi.spyOn(barrilesApi, 'listEmbarrilados').mockResolvedValue([])

    const { wrapper } = await mountView()
    await flushPromises()

    const capacityOptions = wrapper
      .findAll('[data-testid="select-capacidad"] option')
      .map((opt) => opt.text())
    expect(capacityOptions).toEqual(['20 L', '30 L', '50 L'])

    await wrapper.get('[data-testid="select-cerveza"]').setValue('1')
    await wrapper.get('[data-testid="select-capacidad"]').setValue('30')
    await wrapper.get('[data-testid="input-cantidad-barriles"]').setValue('2')

    expect(wrapper.get('[data-testid="litros-requeridos"]').text()).toBe('60 L')
    expect(wrapper.get('[data-testid="saldo-granel-disponible"]').text()).toBe('100 L')
    expect(wrapper.get('[data-testid="calculo-estado"]').text()).toContain('Alcanza')

    await wrapper.get('[data-testid="select-capacidad"]').setValue('50')
    await wrapper.get('[data-testid="input-cantidad-barriles"]').setValue('3')

    expect(wrapper.get('[data-testid="litros-requeridos"]').text()).toBe('150 L')
    expect(wrapper.get('[data-testid="calculo-estado"]').text()).toContain('No alcanza')
    expect(wrapper.get('[data-testid="calculo-estado"]').text()).toContain('50 L')
  })

  it('submits embarrilado successfully, emits toast, and updates stock and historial tables', async () => {
    vi.spyOn(barrilesApi, 'listCervezasActivas')
      .mockResolvedValueOnce([makeCervezaOption({ id: 1, nombre: 'Golden Ale', stockLitros: 150 })])
      .mockResolvedValueOnce([makeCervezaOption({ id: 1, nombre: 'Golden Ale', stockLitros: 50 })])

    vi.spyOn(barrilesApi, 'listBarrilesStock')
      .mockResolvedValueOnce([])
      .mockResolvedValueOnce([
        makeBarrilStock({ id: 9, cervezaId: 1, cervezaNombre: 'Golden Ale', capacidadLitros: 50, cantidadLlenos: 2, litrosEquivalentes: 100 }),
      ])

    const created = makeEmbarrilado({
      id: 31,
      cervezaId: 1,
      cervezaNombre: 'Golden Ale',
      capacidadLitros: 50,
      cantidadBarriles: 2,
      litrosTotales: 100,
      observacion: 'Para despacho',
    })

    vi.spyOn(barrilesApi, 'listEmbarrilados')
      .mockResolvedValueOnce([])
      .mockResolvedValueOnce([created])

    const embarrilarSpy = vi.spyOn(barrilesApi, 'embarrilar').mockResolvedValue(created)

    const { wrapper } = await mountView()
    await flushPromises()
    const toastStore = useToastStore()

    await wrapper.get('[data-testid="select-cerveza"]').setValue('1')
    await wrapper.get('[data-testid="select-capacidad"]').setValue('50')
    await wrapper.get('[data-testid="input-cantidad-barriles"]').setValue('2')
    await wrapper.get('[data-testid="input-observacion"]').setValue('Para despacho')
    await wrapper.get('form').trigger('submit')
    await flushPromises()

    expect(embarrilarSpy).toHaveBeenCalledWith({
      cervezaId: 1,
      capacidadLitros: 50,
      cantidadBarriles: 2,
      observacion: 'Para despacho',
    })
    expect(wrapper.find('[data-testid="create-success"]').exists()).toBe(false)
    expect(toastStore.toasts.some((t) => t.type === 'success' && t.message.includes('Embarrilado #31'))).toBe(true)
    expect(wrapper.get('[data-testid="stock-row-9"]').text()).toContain('50 L')
    expect(wrapper.get('[data-testid="stock-row-9"]').text()).toContain('100 L')
    expect(wrapper.get('[data-testid="embarrilado-row-31"]').text()).toContain('Para despacho')
  })

  it('displays HTTP 409 error when granel liters are insufficient on submit', async () => {
    vi.spyOn(barrilesApi, 'listCervezasActivas').mockResolvedValue([
      makeCervezaOption({ id: 1, nombre: 'Golden Ale', stockLitros: 40 }),
    ])
    vi.spyOn(barrilesApi, 'listBarrilesStock').mockResolvedValue([])
    vi.spyOn(barrilesApi, 'listEmbarrilados').mockResolvedValue([])

    const conflictError = new ApiError('Conflicto', 409, {
      title: 'Litros insuficientes',
      status: 409,
      detail: 'Stock a granel insuficiente: se requieren 100.000 L y hay 40.000 L disponibles.',
    })
    vi.spyOn(barrilesApi, 'embarrilar').mockRejectedValue(conflictError)

    const { wrapper } = await mountView()
    await flushPromises()

    await wrapper.get('[data-testid="select-cerveza"]').setValue('1')
    await wrapper.get('[data-testid="select-capacidad"]').setValue('50')
    await wrapper.get('[data-testid="input-cantidad-barriles"]').setValue('2')
    await wrapper.get('form').trigger('submit')
    await flushPromises()

    expect(wrapper.get('[data-testid="form-error"]').text()).toBe(
      'Stock a granel insuficiente: se requieren 100.000 L y hay 40.000 L disponibles.',
    )
  })

  it('annuls an active embarrilado with motivo, emits toast, and keeps modal open on HTTP 409', async () => {
    const activa = makeEmbarrilado({ id: 12, estado: 'ACTIVO' })
    const anulada = makeEmbarrilado({
      id: 12,
      estado: 'ANULADO',
      anuladoEn: '2026-11-29T12:00:00Z',
      motivoAnulacion: 'Error en capacidad',
    })

    vi.spyOn(barrilesApi, 'listCervezasActivas').mockResolvedValue([makeCervezaOption()])
    vi.spyOn(barrilesApi, 'listBarrilesStock').mockResolvedValue([makeBarrilStock()])
    vi.spyOn(barrilesApi, 'listEmbarrilados')
      .mockResolvedValueOnce([activa])
      .mockResolvedValueOnce([anulada])

    const anularSpy = vi
      .spyOn(barrilesApi, 'anularEmbarrilado')
      .mockRejectedValueOnce(
        new ApiError('Conflicto', 409, {
          title: 'Barriles insuficientes',
          status: 409,
          detail: 'No es posible anular: los barriles ya fueron vendidos.',
        }),
      )
      .mockResolvedValueOnce(anulada)

    const { wrapper } = await mountView()
    await flushPromises()
    const toastStore = useToastStore()

    await wrapper.get('[data-testid="anular-btn-12"]').trigger('click')
    expect(wrapper.find('[data-testid="anular-modal"]').exists()).toBe(true)

    // Client validation requires motivo
    await wrapper.get('[data-testid="anular-modal"] form').trigger('submit')
    await flushPromises()
    expect(anularSpy).not.toHaveBeenCalled()
    expect(wrapper.get('[data-testid="error-motivo"]').text()).toContain('obligatorio')

    // First submit triggers 409 and keeps modal open
    await wrapper.get('[data-testid="input-motivo"]').setValue('Error en capacidad')
    await wrapper.get('[data-testid="anular-modal"] form').trigger('submit')
    await flushPromises()

    expect(wrapper.find('[data-testid="anular-modal"]').exists()).toBe(true)
    expect(wrapper.get('[data-testid="anular-modal-error"]').text()).toBe(
      'No es posible anular: los barriles ya fueron vendidos.',
    )

    // Second submit succeeds, closes modal and updates row
    await wrapper.get('[data-testid="anular-modal"] form').trigger('submit')
    await flushPromises()

    expect(anularSpy).toHaveBeenLastCalledWith(12, { motivo: 'Error en capacidad' })
    expect(toastStore.toasts.some((t) => t.type === 'success' && t.message.includes('Embarrilado #12'))).toBe(true)
    expect(wrapper.find('[data-testid="anular-modal"]').exists()).toBe(false)
    expect(wrapper.get('[data-testid="estado-badge-12"]').text()).toBe('Anulado')
    expect(wrapper.get('[data-testid="embarrilado-row-12"]').text()).toContain('Error en capacidad')
    expect(wrapper.find('[data-testid="anular-btn-12"]').exists()).toBe(false)
  })
})
