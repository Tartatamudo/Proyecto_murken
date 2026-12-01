import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { ApiError } from '@/api/client'
import * as cervezasApi from '../api'
import type { Cerveza } from '../types'
import CervezasView from '../views/CervezasView.vue'

function makeCerveza(overrides: Partial<Cerveza> = {}): Cerveza {
  return {
    id: 1,
    nombre: 'Murken Amber Ale',
    estilo: 'Amber Ale',
    stockLitros: 0,
    activo: true,
    createdAt: '2026-11-29T00:00:00Z',
    updatedAt: '2026-11-29T00:00:00Z',
    ...overrides,
  }
}

function mountView() {
  return mount(CervezasView, {
    global: {
      plugins: [createPinia()],
    },
  })
}

describe('CervezasView', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.restoreAllMocks()
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('renders cervezas list with bulk stock in es-CL liters and dash for empty estilo', async () => {
    vi.spyOn(cervezasApi, 'listCervezas').mockResolvedValue([
      makeCerveza({ id: 1, nombre: 'Murken Amber Ale', estilo: 'Amber Ale', stockLitros: 0 }),
      makeCerveza({
        id: 2,
        nombre: 'Murken Stout',
        estilo: null,
        stockLitros: 150.25,
        activo: false,
      }),
    ])

    const wrapper = mountView()
    await flushPromises()

    expect(wrapper.text()).toContain('Murken Amber Ale')
    expect(wrapper.text()).toContain('Amber Ale')
    expect(wrapper.get('[data-testid="stock-litros-1"]').text()).toBe('0 L')
    expect(wrapper.get('[data-testid="estado-badge-1"]').text()).toBe('Activa')

    expect(wrapper.text()).toContain('Murken Stout')
    expect(wrapper.get('[data-testid="cerveza-row-2"]').text()).toContain('—')
    expect(wrapper.get('[data-testid="stock-litros-2"]').text()).toBe('150,25 L')
    expect(wrapper.get('[data-testid="estado-badge-2"]').text()).toBe('Inactiva')
  })

  it('debounces search query by 250ms, keeps table mounted while loading, and filters by active state', async () => {
    vi.useFakeTimers()
    let resolveSearch!: (items: Cerveza[]) => void
    const listSpy = vi
      .spyOn(cervezasApi, 'listCervezas')
      .mockResolvedValueOnce([makeCerveza()])
      .mockImplementationOnce(
        () =>
          new Promise<Cerveza[]>((resolve) => {
            resolveSearch = resolve
          }),
      )
      .mockResolvedValue([makeCerveza()])

    const wrapper = mountView()
    await flushPromises()
    expect(listSpy).toHaveBeenCalledTimes(1)

    await wrapper.get('[data-testid="search-input"]').setValue('Amb')
    await wrapper.get('[data-testid="search-input"]').setValue('Amber')
    expect(listSpy).toHaveBeenCalledTimes(1)

    vi.advanceTimersByTime(249)
    expect(listSpy).toHaveBeenCalledTimes(1)

    vi.advanceTimersByTime(1)
    await flushPromises()
    expect(listSpy).toHaveBeenCalledTimes(2)
    expect(listSpy).toHaveBeenLastCalledWith({ q: 'Amber' })

    expect(wrapper.find('[data-testid="cervezas-table"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="cervezas-loading"]').exists()).toBe(false)

    resolveSearch([makeCerveza()])
    await flushPromises()

    await wrapper.get('[data-testid="filter-activos"]').trigger('click')
    await flushPromises()
    expect(listSpy).toHaveBeenLastCalledWith({ activo: true, q: 'Amber' })

    await wrapper.get('[data-testid="filter-inactivos"]').trigger('click')
    await flushPromises()
    expect(listSpy).toHaveBeenLastCalledWith({ activo: false, q: 'Amber' })
  })

  it('creates cerveza without editable stockLitros input and displays initial 0 L notice', async () => {
    vi.spyOn(cervezasApi, 'listCervezas').mockResolvedValue([])
    const created = makeCerveza({
      id: 10,
      nombre: 'Murken Pilsner',
      estilo: 'Pilsner',
      stockLitros: 0,
    })
    const createSpy = vi.spyOn(cervezasApi, 'createCerveza').mockResolvedValue(created)

    const wrapper = mountView()
    await flushPromises()

    await wrapper.get('[data-testid="new-cerveza-btn"]').trigger('click')

    expect(wrapper.find('input[name="stockLitros"]').exists()).toBe(false)
    expect(wrapper.get('[data-testid="cerveza-modal"]').findAll('input').length).toBe(2)
    expect(wrapper.get('[data-testid="stock-readonly-notice"]').text()).toContain('0 L')

    await wrapper.get('[data-testid="input-nombre"]').setValue('Murken Pilsner')
    await wrapper.get('[data-testid="input-estilo"]').setValue('Pilsner')
    await wrapper.get('form').trigger('submit')
    await flushPromises()

    expect(createSpy).toHaveBeenCalledWith({
      nombre: 'Murken Pilsner',
      estilo: 'Pilsner',
    })
    expect(wrapper.find('[data-testid="cerveza-modal"]').exists()).toBe(false)
    expect(wrapper.text()).toContain('Murken Pilsner')
  })

  it('validates form inputs in client and displays HTTP 409 ProblemDetail on duplicate nombre', async () => {
    vi.spyOn(cervezasApi, 'listCervezas').mockResolvedValue([])
    const conflictError = new ApiError('Conflicto', 409, {
      title: 'Conflicto',
      status: 409,
      detail: "Ya existe una cerveza con el nombre 'Murken Amber Ale'",
      errors: { nombre: 'Ya existe una cerveza con ese nombre' },
    })
    const createSpy = vi.spyOn(cervezasApi, 'createCerveza').mockRejectedValue(conflictError)

    const wrapper = mountView()
    await flushPromises()

    await wrapper.get('[data-testid="new-cerveza-btn"]').trigger('click')
    await wrapper.get('[data-testid="input-nombre"]').setValue('   ')
    await wrapper.get('[data-testid="input-estilo"]').setValue('x'.repeat(81))
    await wrapper.get('form').trigger('submit')
    await flushPromises()

    expect(createSpy).not.toHaveBeenCalled()
    expect(wrapper.get('[data-testid="error-nombre"]').text()).toContain('obligatorio')
    expect(wrapper.get('[data-testid="error-estilo"]').text()).toContain('80 caracteres')

    await wrapper.get('[data-testid="input-nombre"]').setValue('Murken Amber Ale')
    await wrapper.get('[data-testid="input-estilo"]').setValue('Amber Ale')
    await wrapper.get('form').trigger('submit')
    await flushPromises()

    expect(createSpy).toHaveBeenCalledTimes(1)
    expect(wrapper.find('[data-testid="cerveza-modal"]').exists()).toBe(true)
    expect(wrapper.get('[data-testid="modal-error"]').text()).toBe(
      "Ya existe una cerveza con el nombre 'Murken Amber Ale'",
    )
    expect(wrapper.get('[data-testid="error-nombre"]').text()).toBe('Ya existe una cerveza con ese nombre')
  })

  it('edits cerveza without editable stockLitros field and displays readonly liters notice', async () => {
    const original = makeCerveza({
      id: 4,
      nombre: 'Murken IPA',
      estilo: 'IPA',
      stockLitros: 85.5,
    })
    const updated = makeCerveza({
      id: 4,
      nombre: 'Murken Session IPA',
      estilo: null,
      stockLitros: 85.5,
    })
    vi.spyOn(cervezasApi, 'listCervezas').mockResolvedValue([original])
    const updateSpy = vi.spyOn(cervezasApi, 'updateCerveza').mockResolvedValue(updated)

    const wrapper = mountView()
    await flushPromises()

    await wrapper.get('[data-testid="edit-btn-4"]').trigger('click')
    expect(wrapper.get('[data-testid="stock-readonly-notice"]').text()).toContain('85,5 L')
    expect(wrapper.get('[data-testid="stock-readonly-notice"]').text().toLowerCase()).not.toContain('solo lectura')
    expect(wrapper.get('[data-testid="cerveza-modal"]').findAll('input').length).toBe(2)

    await wrapper.get('[data-testid="input-nombre"]').setValue('Murken Session IPA')
    await wrapper.get('[data-testid="input-estilo"]').setValue('')
    await wrapper.get('form').trigger('submit')
    await flushPromises()

    expect(updateSpy).toHaveBeenCalledWith(4, {
      nombre: 'Murken Session IPA',
      estilo: null,
    })
    expect(wrapper.get('[data-testid="cerveza-row-4"]').text()).toContain('Murken Session IPA')
    expect(wrapper.get('[data-testid="cerveza-row-4"]').text()).toContain('—')
  })

  it('toggles cerveza activa/inactiva state from table action button', async () => {
    const active = makeCerveza({ id: 7, nombre: 'Murken Porter', activo: true })
    const inactive = makeCerveza({ id: 7, nombre: 'Murken Porter', activo: false })
    vi.spyOn(cervezasApi, 'listCervezas').mockResolvedValue([active])
    const estadoSpy = vi.spyOn(cervezasApi, 'updateCervezaEstado').mockResolvedValue(inactive)

    const wrapper = mountView()
    await flushPromises()

    const toggleBtn = wrapper.get('[data-testid="toggle-btn-7"]')
    expect(toggleBtn.text()).toBe('Desactivar')

    await toggleBtn.trigger('click')
    await flushPromises()

    expect(estadoSpy).toHaveBeenCalledWith(7, false)
    expect(wrapper.get('[data-testid="toggle-btn-7"]').text()).toBe('Activar')
    expect(wrapper.get('[data-testid="estado-badge-7"]').text()).toBe('Inactiva')
  })
})
