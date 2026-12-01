import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'
import { ApiError } from '@/api/client'
import * as alertasApi from '@/modules/alertas/api'
import { useAlertasStore } from '@/modules/alertas/store'
import { useToastStore } from '@/stores/toast'
import * as comprasApi from '../api'
import type { Compra, InsumoActivoOption } from '../types'
import ComprasView from '../views/ComprasView.vue'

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

async function mountView(initialPath = '/compras') {
  const pinia = createPinia()
  setActivePinia(pinia)

  const router = createRouter({
    history: createMemoryHistory(),
    routes: [{ path: '/compras', name: 'compras', component: ComprasView }],
  })
  await router.push(initialPath)
  await router.isReady()

  const wrapper = mount(ComprasView, {
    global: {
      plugins: [pinia, router],
    },
  })

  return { wrapper, router }
}

describe('ComprasView', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.restoreAllMocks()
  })

  it('preselects insumo from ?insumoId query param on load and when query changes', async () => {
    vi.spyOn(comprasApi, 'listInsumosActivos').mockResolvedValue([
      makeInsumoOption({ id: 1, nombre: 'Malta Pilsen' }),
      makeInsumoOption({ id: 10, nombre: 'Lúpulo Citra', unidadMedida: 'g' }),
    ])
    vi.spyOn(comprasApi, 'listCompras').mockResolvedValue([])

    const { wrapper, router } = await mountView('/compras?insumoId=10')
    await flushPromises()

    expect((wrapper.get('[data-testid="select-insumo"]').element as HTMLSelectElement).value).toBe('10')

    await router.push('/compras?insumoId=1')
    await flushPromises()
    expect((wrapper.get('[data-testid="select-insumo"]').element as HTMLSelectElement).value).toBe('1')
  })

  it('performs bidirectional assisted calculation between costoUnitario and costoTotal', async () => {
    vi.spyOn(comprasApi, 'listInsumosActivos').mockResolvedValue([makeInsumoOption()])
    vi.spyOn(comprasApi, 'listCompras').mockResolvedValue([])

    const { wrapper } = await mountView()
    await flushPromises()

    const cantidadInput = wrapper.get('[data-testid="input-cantidad"]')
    const unitarioInput = wrapper.get('[data-testid="input-costo-unitario"]')
    const totalInput = wrapper.get('[data-testid="input-costo-total"]')

    await cantidadInput.setValue('3')
    await unitarioInput.setValue('1000')
    expect((totalInput.element as HTMLInputElement).value).toBe('3000')

    // Fine adjustment on costoTotal recalculates costoUnitario without overwriting costoTotal
    await totalInput.setValue('3001')
    expect((totalInput.element as HTMLInputElement).value).toBe('3001')
    expect((unitarioInput.element as HTMLInputElement).value).toBe('1000.33')

    // Updating cantidad recalculates costoTotal from current costoUnitario
    await cantidadInput.setValue('4')
    expect((totalInput.element as HTMLInputElement).value).toBe('4001.32')
  })

  it('registers a new compra, emits toast, updates table in es-CL format and refreshes alertas store', async () => {
    vi.spyOn(comprasApi, 'listInsumosActivos').mockResolvedValue([
      makeInsumoOption({ id: 1, nombre: 'Malta Pilsen', stockActual: 5 }),
    ])
    vi.spyOn(comprasApi, 'listCompras').mockResolvedValue([])

    const created = makeCompra({
      id: 21,
      insumoId: 1,
      insumoNombre: 'Malta Pilsen',
      cantidad: 20,
      costoUnitario: 1250,
      costoTotal: 25000,
      observacion: 'Compra directa',
      stockResultante: 25,
    })
    const createSpy = vi.spyOn(comprasApi, 'createCompra').mockResolvedValue(created)
    const alertasResumenSpy = vi
      .spyOn(alertasApi, 'fetchAlertasResumen')
      .mockResolvedValue({ totalActivas: 0 })

    const { wrapper } = await mountView()
    await flushPromises()

    const alertasStore = useAlertasStore()
    const toastStore = useToastStore()
    const refrescarSpy = vi.spyOn(alertasStore, 'refrescarResumen')

    await wrapper.get('[data-testid="select-insumo"]').setValue('1')
    await wrapper.get('[data-testid="input-cantidad"]').setValue('20')
    await wrapper.get('[data-testid="input-costo-unitario"]').setValue('1250')
    await wrapper.get('[data-testid="input-observacion"]').setValue('Compra directa')
    await wrapper.get('form').trigger('submit')
    await flushPromises()

    expect(createSpy).toHaveBeenCalledWith({
      insumoId: 1,
      cantidad: 20,
      costoUnitario: 1250,
      costoTotal: 25000,
      observacion: 'Compra directa',
    })
    expect(refrescarSpy).toHaveBeenCalledTimes(1)
    expect(alertasResumenSpy).toHaveBeenCalledTimes(1)
    expect(wrapper.find('[data-testid="create-success"]').exists()).toBe(false)
    expect(toastStore.toasts.some((t) => t.type === 'success' && t.message.includes('Malta Pilsen'))).toBe(true)
    expect(wrapper.get('[data-testid="compra-row-21"]').text()).toContain('20 kg')
    expect(wrapper.get('[data-testid="compra-row-21"]').text()).toContain('$1.250')
    expect(wrapper.get('[data-testid="compra-row-21"]').text()).toContain('$25.000')
  })

  it('filters compra history by insumo, estado and dates and clears filters', async () => {
    vi.spyOn(comprasApi, 'listInsumosActivos').mockResolvedValue([
      makeInsumoOption({ id: 1, nombre: 'Malta Pilsen' }),
      makeInsumoOption({ id: 2, nombre: 'Lúpulo Citra', unidadMedida: 'g' }),
    ])
    const listSpy = vi.spyOn(comprasApi, 'listCompras').mockResolvedValue([makeCompra()])

    const { wrapper } = await mountView()
    await flushPromises()
    expect(listSpy).toHaveBeenCalledTimes(1)

    await wrapper.get('[data-testid="filter-insumo"]').setValue('2')
    await flushPromises()
    expect(listSpy).toHaveBeenLastCalledWith({ insumoId: 2 })

    await wrapper.get('[data-testid="filter-estado"]').setValue('ANULADA')
    await flushPromises()
    expect(listSpy).toHaveBeenLastCalledWith({ insumoId: 2, estado: 'ANULADA' })

    await wrapper.get('[data-testid="filter-desde"]').setValue('2026-11-01')
    await wrapper.get('[data-testid="filter-hasta"]').setValue('2026-11-30')
    await flushPromises()
    expect(listSpy).toHaveBeenLastCalledWith({
      insumoId: 2,
      estado: 'ANULADA',
      desde: '2026-11-01',
      hasta: '2026-11-30',
    })

    await wrapper.get('[data-testid="clear-filters-btn"]').trigger('click')
    await flushPromises()
    expect(listSpy).toHaveBeenLastCalledWith({})
  })

  it('annuls an active compra with motivo, emits toast, updates row to ANULADA and refreshes alertas', async () => {
    const activa = makeCompra({ id: 10, estado: 'ACTIVA' })
    const anulada = makeCompra({
      id: 10,
      estado: 'ANULADA',
      anuladaEn: '2026-11-29T06:30:00Z',
      motivoAnulacion: 'Error de digitación en cantidad',
      stockResultante: 5,
    })

    vi.spyOn(comprasApi, 'listInsumosActivos').mockResolvedValue([makeInsumoOption()])
    vi.spyOn(comprasApi, 'listCompras').mockResolvedValue([activa])
    const anularSpy = vi.spyOn(comprasApi, 'anularCompra').mockResolvedValue(anulada)
    vi.spyOn(alertasApi, 'fetchAlertasResumen').mockResolvedValue({ totalActivas: 1 })

    const { wrapper } = await mountView()
    await flushPromises()

    const alertasStore = useAlertasStore()
    const toastStore = useToastStore()
    const refrescarSpy = vi.spyOn(alertasStore, 'refrescarResumen')

    await wrapper.get('[data-testid="anular-btn-10"]').trigger('click')
    expect(wrapper.find('[data-testid="anular-modal"]').exists()).toBe(true)
    expect(wrapper.get('[data-testid="anular-modal"]').text()).toContain('Se descontará esta cantidad de tu inventario')
    expect(wrapper.get('[data-testid="anular-modal"]').text().toLowerCase()).not.toContain('kardex')

    // Client validation requires motivo
    await wrapper.get('[data-testid="anular-modal"] form').trigger('submit')
    await flushPromises()
    expect(anularSpy).not.toHaveBeenCalled()
    expect(wrapper.get('[data-testid="error-motivo"]').text()).toContain('obligatorio')

    await wrapper.get('[data-testid="input-motivo"]').setValue('Error de digitación en cantidad')
    await wrapper.get('[data-testid="anular-modal"] form').trigger('submit')
    await flushPromises()

    expect(anularSpy).toHaveBeenCalledWith(10, { motivo: 'Error de digitación en cantidad' })
    expect(refrescarSpy).toHaveBeenCalledTimes(1)
    expect(toastStore.toasts.some((t) => t.type === 'success' && t.message.includes('Compra #10'))).toBe(true)
    expect(wrapper.find('[data-testid="anular-modal"]').exists()).toBe(false)
    expect(wrapper.get('[data-testid="estado-badge-10"]').text()).toBe('Anulada')
    expect(wrapper.get('[data-testid="compra-row-10"]').text()).toContain('Error de digitación en cantidad')
    expect(wrapper.find('[data-testid="anular-btn-10"]').exists()).toBe(false)
  })

  it('keeps anular modal open and shows HTTP 409 error when insumo stock is insufficient', async () => {
    const activa = makeCompra({ id: 15, estado: 'ACTIVA', cantidad: 50 })
    vi.spyOn(comprasApi, 'listInsumosActivos').mockResolvedValue([makeInsumoOption()])
    vi.spyOn(comprasApi, 'listCompras').mockResolvedValue([activa])

    const conflictError = new ApiError('Conflicto', 409, {
      title: 'Stock insuficiente',
      status: 409,
      detail: 'No es posible anular: parte del insumo ya fue consumido en producción.',
    })
    vi.spyOn(comprasApi, 'anularCompra').mockRejectedValue(conflictError)

    const { wrapper } = await mountView()
    await flushPromises()

    await wrapper.get('[data-testid="anular-btn-15"]').trigger('click')
    await wrapper.get('[data-testid="input-motivo"]').setValue('Intento de anulación')
    await wrapper.get('[data-testid="anular-modal"] form').trigger('submit')
    await flushPromises()

    expect(wrapper.find('[data-testid="anular-modal"]').exists()).toBe(true)
    expect(wrapper.get('[data-testid="anular-modal-error"]').text()).toBe(
      'No es posible anular: parte del insumo ya fue consumido en producción.',
    )
    expect(wrapper.get('[data-testid="estado-badge-15"]').text()).toBe('Activa')
  })
})
