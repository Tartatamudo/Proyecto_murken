import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { ApiError } from '@/api/client'
import * as insumosApi from '../api'
import { UNIDADES_MEDIDA, type Insumo } from '../types'
import InsumosView from '../views/InsumosView.vue'

function makeInsumo(overrides: Partial<Insumo> = {}): Insumo {
  return {
    id: 1,
    nombre: 'Malta Pilsen',
    unidadMedida: 'kg',
    stockActual: 5,
    stockMinimo: 10,
    activo: true,
    enAlerta: true,
    createdAt: '2026-11-29T00:00:00Z',
    updatedAt: '2026-11-29T00:00:00Z',
    ...overrides,
  }
}

function mountView() {
  return mount(InsumosView, {
    global: {
      plugins: [createPinia()],
    },
  })
}

describe('InsumosView', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.restoreAllMocks()
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('renders insumos list with uniform red/emerald enAlerta badges and es-CL formatting', async () => {
    vi.spyOn(insumosApi, 'listInsumos').mockResolvedValue([
      makeInsumo({ id: 1, nombre: 'Malta Pilsen', stockActual: 5, stockMinimo: 10, enAlerta: true }),
      makeInsumo({
        id: 2,
        nombre: 'Agua tratada',
        unidadMedida: 'L',
        stockActual: 120.5,
        stockMinimo: 50,
        enAlerta: false,
      }),
    ])

    const wrapper = mountView()
    await flushPromises()

    expect(wrapper.text()).toContain('Malta Pilsen')
    expect(wrapper.text()).toContain('5')
    expect(wrapper.text()).toContain('10')
    const alertBadge = wrapper.get('[data-testid="alerta-badge-1"]')
    expect(alertBadge.text()).toBe('Bajo mínimo')
    expect(alertBadge.classes()).toContain('bg-red-100')
    expect(alertBadge.classes()).toContain('text-red-800')

    expect(wrapper.text()).toContain('Agua tratada')
    expect(wrapper.text()).toContain('120,5')
    const okBadge = wrapper.get('[data-testid="alerta-badge-2"]')
    expect(okBadge.text()).toBe('Bien')
    expect(okBadge.classes()).toContain('bg-emerald-100')
  })

  it('debounces search query by 250ms, keeps table mounted while loading, and filters by active state', async () => {
    vi.useFakeTimers()
    let resolveSearch!: (items: Insumo[]) => void
    const listSpy = vi
      .spyOn(insumosApi, 'listInsumos')
      .mockResolvedValueOnce([makeInsumo()])
      .mockImplementationOnce(
        () =>
          new Promise<Insumo[]>((resolve) => {
            resolveSearch = resolve
          }),
      )
      .mockResolvedValue([makeInsumo()])

    const wrapper = mountView()
    await flushPromises()
    expect(listSpy).toHaveBeenCalledTimes(1)

    await wrapper.get('[data-testid="search-input"]').setValue('Ma')
    await wrapper.get('[data-testid="search-input"]').setValue('Malta')
    expect(listSpy).toHaveBeenCalledTimes(1)

    vi.advanceTimersByTime(249)
    expect(listSpy).toHaveBeenCalledTimes(1)

    vi.advanceTimersByTime(1)
    await flushPromises()
    expect(listSpy).toHaveBeenCalledTimes(2)
    expect(listSpy).toHaveBeenLastCalledWith({ q: 'Malta' })

    // Table stays mounted with subtle opacity while loading with existing items
    expect(wrapper.find('[data-testid="insumos-table"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="insumos-loading"]').exists()).toBe(false)

    resolveSearch([makeInsumo()])
    await flushPromises()

    await wrapper.get('[data-testid="filter-activos"]').trigger('click')
    await flushPromises()
    expect(listSpy).toHaveBeenLastCalledWith({ activo: true, q: 'Malta' })

    await wrapper.get('[data-testid="filter-inactivos"]').trigger('click')
    await flushPromises()
    expect(listSpy).toHaveBeenLastCalledWith({ activo: false, q: 'Malta' })
  })

  it('provides closed unidadMedida selector and creates insumo without editable stockActual', async () => {
    vi.spyOn(insumosApi, 'listInsumos').mockResolvedValue([])
    const created = makeInsumo({
      id: 10,
      nombre: 'Lúpulo Citra',
      unidadMedida: 'g',
      stockActual: 0,
      stockMinimo: 100,
      enAlerta: true,
    })
    const createSpy = vi.spyOn(insumosApi, 'createInsumo').mockResolvedValue(created)

    const wrapper = mountView()
    await flushPromises()

    await wrapper.get('[data-testid="new-insumo-btn"]').trigger('click')

    const options = wrapper
      .findAll('[data-testid="select-unidad"] option')
      .map((opt) => (opt.element as HTMLOptionElement).value)
    expect(options).toEqual([...UNIDADES_MEDIDA])
    expect(wrapper.find('input[name="stockActual"]').exists()).toBe(false)
    expect(wrapper.get('[data-testid="stock-readonly-notice"]').text()).toContain('0')

    await wrapper.get('[data-testid="input-nombre"]').setValue('Lúpulo Citra')
    await wrapper.get('[data-testid="select-unidad"]').setValue('g')
    await wrapper.get('[data-testid="input-stock-minimo"]').setValue('100')
    await wrapper.get('form').trigger('submit')
    await flushPromises()

    expect(createSpy).toHaveBeenCalledWith({
      nombre: 'Lúpulo Citra',
      unidadMedida: 'g',
      stockMinimo: 100,
    })
    expect(wrapper.find('[data-testid="insumo-modal"]').exists()).toBe(false)
    expect(wrapper.text()).toContain('Lúpulo Citra')
  })

  it('validates form inputs in client and displays ProblemDetail errors from backend', async () => {
    vi.spyOn(insumosApi, 'listInsumos').mockResolvedValue([])
    const conflictError = new ApiError('Conflicto', 409, {
      title: 'Conflicto',
      status: 409,
      detail: 'Nombre duplicado',
      errors: { nombre: 'Ya existe un insumo con ese nombre' },
    })
    const createSpy = vi.spyOn(insumosApi, 'createInsumo').mockRejectedValue(conflictError)

    const wrapper = mountView()
    await flushPromises()

    await wrapper.get('[data-testid="new-insumo-btn"]').trigger('click')
    await wrapper.get('[data-testid="input-nombre"]').setValue('   ')
    await wrapper.get('[data-testid="input-stock-minimo"]').setValue('-5')
    await wrapper.get('form').trigger('submit')
    await flushPromises()

    expect(createSpy).not.toHaveBeenCalled()
    expect(wrapper.get('[data-testid="error-nombre"]').text()).toContain('obligatorio')
    expect(wrapper.get('[data-testid="error-stock-minimo"]').text()).toContain('mayor o igual a 0')

    await wrapper.get('[data-testid="input-nombre"]').setValue('Malta Pilsen')
    await wrapper.get('[data-testid="input-stock-minimo"]').setValue('10')
    await wrapper.get('form').trigger('submit')
    await flushPromises()

    expect(createSpy).toHaveBeenCalledTimes(1)
    expect(wrapper.find('[data-testid="insumo-modal"]').exists()).toBe(true)
    expect(wrapper.get('[data-testid="modal-error"]').text()).toBe('Nombre duplicado')
    expect(wrapper.get('[data-testid="error-nombre"]').text()).toBe('Ya existe un insumo con ese nombre')
  })

  it('edits insumo without editable stockActual field', async () => {
    const original = makeInsumo({ id: 4, nombre: 'Malta Munich', stockActual: 22.5, stockMinimo: 10, enAlerta: false })
    const updated = makeInsumo({ id: 4, nombre: 'Malta Munich II', stockActual: 22.5, stockMinimo: 30, enAlerta: true })
    vi.spyOn(insumosApi, 'listInsumos').mockResolvedValue([original])
    const updateSpy = vi.spyOn(insumosApi, 'updateInsumo').mockResolvedValue(updated)

    const wrapper = mountView()
    await flushPromises()

    await wrapper.get('[data-testid="edit-btn-4"]').trigger('click')
    expect(wrapper.get('[data-testid="stock-readonly-notice"]').text()).toContain('22,5 kg')
    expect(wrapper.get('[data-testid="stock-readonly-notice"]').text().toLowerCase()).not.toContain('solo lectura')
    expect(wrapper.get('[data-testid="insumo-modal"]').findAll('input').length).toBe(2)

    await wrapper.get('[data-testid="input-nombre"]').setValue('Malta Munich II')
    await wrapper.get('[data-testid="input-stock-minimo"]').setValue('30')
    await wrapper.get('form').trigger('submit')
    await flushPromises()

    expect(updateSpy).toHaveBeenCalledWith(4, {
      nombre: 'Malta Munich II',
      unidadMedida: 'kg',
      stockMinimo: 30,
    })
    expect(wrapper.get('[data-testid="alerta-badge-4"]').text()).toBe('Bajo mínimo')
    expect(wrapper.get('[data-testid="alerta-badge-4"]').classes()).toContain('bg-red-100')
  })

  it('toggles insumo activo/inactivo state from table action button', async () => {
    const active = makeInsumo({ id: 7, nombre: 'Clarificante Irish Moss', activo: true })
    const inactive = makeInsumo({ id: 7, nombre: 'Clarificante Irish Moss', activo: false })
    vi.spyOn(insumosApi, 'listInsumos').mockResolvedValue([active])
    const estadoSpy = vi.spyOn(insumosApi, 'updateInsumoEstado').mockResolvedValue(inactive)

    const wrapper = mountView()
    await flushPromises()

    const toggleBtn = wrapper.get('[data-testid="toggle-btn-7"]')
    expect(toggleBtn.text()).toBe('Desactivar')

    await toggleBtn.trigger('click')
    await flushPromises()

    expect(estadoSpy).toHaveBeenCalledWith(7, false)
    expect(wrapper.get('[data-testid="toggle-btn-7"]').text()).toBe('Activar')
    expect(wrapper.text()).toContain('Inactivo')
  })
})
