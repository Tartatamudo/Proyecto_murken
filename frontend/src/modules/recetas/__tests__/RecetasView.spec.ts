import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'
import { ApiError } from '@/api/client'
import * as recetasApi from '../api'
import type { CervezaOption, InsumoOption, Receta } from '../types'
import RecetasView from '../views/RecetasView.vue'

function makeCervezaOption(overrides: Partial<CervezaOption> = {}): CervezaOption {
  return {
    id: 1,
    nombre: 'Murken Amber Ale',
    estilo: 'Amber Ale',
    stockLitros: 80,
    activo: true,
    ...overrides,
  }
}

function makeInsumoOption(overrides: Partial<InsumoOption> = {}): InsumoOption {
  return {
    id: 10,
    nombre: 'Malta Pilsen',
    unidadMedida: 'kg',
    stockActual: 100,
    activo: true,
    ...overrides,
  }
}

function makeReceta(overrides: Partial<Receta> = {}): Receta {
  return {
    id: 1,
    nombre: 'Receta Amber Ale 200 L',
    cervezaId: 1,
    cervezaNombre: 'Murken Amber Ale',
    litrosRendimiento: 200,
    activa: true,
    insumos: [
      {
        insumoId: 10,
        insumoNombre: 'Malta Pilsen',
        unidadMedida: 'kg',
        cantidad: 42.5,
      },
      {
        insumoId: 11,
        insumoNombre: 'Lúpulo Cascade',
        unidadMedida: 'g',
        cantidad: 350,
      },
    ],
    createdAt: '2026-11-29T00:00:00Z',
    updatedAt: '2026-11-29T00:00:00Z',
    ...overrides,
  }
}

async function mountView() {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/recetas', name: 'recetas', component: RecetasView },
      { path: '/produccion', name: 'produccion', component: { template: '<div />' } },
      { path: '/cervezas', name: 'cervezas', component: { template: '<div />' } },
      { path: '/insumos', name: 'insumos', component: { template: '<div />' } },
    ],
  })
  await router.push('/recetas')
  await router.isReady()
  const pushSpy = vi.spyOn(router, 'push')

  const wrapper = mount(RecetasView, {
    global: {
      plugins: [createPinia(), router],
    },
  })

  return { wrapper, router, pushSpy }
}

describe('RecetasView', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.restoreAllMocks()
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('renders recetas list with ingredient details and navigates to /produccion when Preparar is clicked', async () => {
    vi.spyOn(recetasApi, 'listCervezasActivas').mockResolvedValue([makeCervezaOption()])
    vi.spyOn(recetasApi, 'listInsumosActivos').mockResolvedValue([
      makeInsumoOption(),
      makeInsumoOption({ id: 11, nombre: 'Lúpulo Cascade', unidadMedida: 'g' }),
    ])
    vi.spyOn(recetasApi, 'listRecetas').mockResolvedValue([
      makeReceta({ id: 1, activa: true }),
      makeReceta({
        id: 2,
        nombre: 'Receta Stout Antigua',
        cervezaId: 2,
        cervezaNombre: 'Murken Stout',
        litrosRendimiento: 100,
        activa: false,
        insumos: [
          { insumoId: 10, insumoNombre: 'Malta Pilsen', unidadMedida: 'kg', cantidad: 25 },
        ],
      }),
    ])

    const { wrapper, pushSpy } = await mountView()
    await flushPromises()

    expect(wrapper.text()).toContain('Receta Amber Ale 200 L')
    expect(wrapper.text()).toContain('Murken Amber Ale')
    expect(wrapper.get('[data-testid="rendimiento-1"]').text()).toBe('200 L')
    expect(wrapper.get('[data-testid="insumos-list-1"]').text()).toContain('Malta Pilsen')
    expect(wrapper.get('[data-testid="insumos-list-1"]').text()).toContain('42,5 kg')
    expect(wrapper.get('[data-testid="insumos-list-1"]').text()).toContain('Lúpulo Cascade')
    expect(wrapper.get('[data-testid="insumos-list-1"]').text()).toContain('350 g')
    expect(wrapper.get('[data-testid="estado-badge-1"]').text()).toBe('Activa')

    expect(wrapper.get('[data-testid="estado-badge-2"]').text()).toBe('Inactiva')
    expect(wrapper.find('[data-testid="preparar-btn-2"]').exists()).toBe(false)

    await wrapper.get('[data-testid="preparar-btn-1"]').trigger('click')
    expect(pushSpy).toHaveBeenCalledWith({
      path: '/produccion',
      query: { recetaId: '1' },
    })
  })

  it('debounces search query by 250ms, keeps table mounted while loading, and filters by cervezaId and activa state', async () => {
    vi.useFakeTimers()
    vi.spyOn(recetasApi, 'listCervezasActivas').mockResolvedValue([
      makeCervezaOption({ id: 1, nombre: 'Murken Amber Ale' }),
      makeCervezaOption({ id: 2, nombre: 'Murken IPA' }),
    ])
    vi.spyOn(recetasApi, 'listInsumosActivos').mockResolvedValue([makeInsumoOption()])
    let resolveSearch!: (items: Receta[]) => void
    const listSpy = vi
      .spyOn(recetasApi, 'listRecetas')
      .mockResolvedValueOnce([makeReceta()])
      .mockImplementationOnce(
        () =>
          new Promise<Receta[]>((resolve) => {
            resolveSearch = resolve
          }),
      )
      .mockResolvedValue([makeReceta()])

    const { wrapper } = await mountView()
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

    expect(wrapper.find('[data-testid="recetas-table"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="recetas-loading"]').exists()).toBe(false)

    resolveSearch([makeReceta()])
    await flushPromises()

    await wrapper.get('[data-testid="filter-cerveza"]').setValue('2')
    await flushPromises()
    expect(listSpy).toHaveBeenLastCalledWith({ cervezaId: 2, q: 'Amber' })

    await wrapper.get('[data-testid="filter-activas"]').trigger('click')
    await flushPromises()
    expect(listSpy).toHaveBeenLastCalledWith({ activa: true, cervezaId: 2, q: 'Amber' })

    await wrapper.get('[data-testid="filter-inactivas"]').trigger('click')
    await flushPromises()
    expect(listSpy).toHaveBeenLastCalledWith({ activa: false, cervezaId: 2, q: 'Amber' })
  })

  it('shows actionable empty state with links to /cervezas and /insumos', async () => {
    vi.spyOn(recetasApi, 'listCervezasActivas').mockResolvedValue([])
    vi.spyOn(recetasApi, 'listInsumosActivos').mockResolvedValue([])
    vi.spyOn(recetasApi, 'listRecetas').mockResolvedValue([])

    const { wrapper } = await mountView()
    await flushPromises()

    const emptyState = wrapper.get('[data-testid="recetas-empty"]')
    expect(emptyState.get('[data-testid="recetas-empty-cervezas-link"]').attributes('href')).toBe(
      '/cervezas',
    )
    expect(emptyState.get('[data-testid="recetas-empty-insumos-link"]').attributes('href')).toBe(
      '/insumos',
    )
  })

  it('creates a receta with multiple insumos and displays selected units', async () => {
    vi.spyOn(recetasApi, 'listCervezasActivas').mockResolvedValue([makeCervezaOption()])
    vi.spyOn(recetasApi, 'listInsumosActivos').mockResolvedValue([
      makeInsumoOption({ id: 10, nombre: 'Malta Pilsen', unidadMedida: 'kg' }),
      makeInsumoOption({ id: 11, nombre: 'Lúpulo Cascade', unidadMedida: 'g' }),
    ])
    vi.spyOn(recetasApi, 'listRecetas').mockResolvedValue([])

    const created = makeReceta({ id: 9, nombre: 'Nueva Amber 150 L', litrosRendimiento: 150 })
    const createSpy = vi.spyOn(recetasApi, 'createReceta').mockResolvedValue(created)

    const { wrapper } = await mountView()
    await flushPromises()

    await wrapper.get('[data-testid="new-receta-btn"]').trigger('click')
    await wrapper.get('[data-testid="input-nombre"]').setValue('Nueva Amber 150 L')
    await wrapper.get('[data-testid="select-cerveza"]').setValue('1')
    await wrapper.get('[data-testid="input-litros-rendimiento"]').setValue('150')

    await wrapper.get('[data-testid="select-insumo-0"]').setValue('10')
    expect(wrapper.get('[data-testid="insumo-unidad-0"]').text()).toBe('kg')
    await wrapper.get('[data-testid="input-cantidad-0"]').setValue('35.5')

    await wrapper.get('[data-testid="add-insumo-btn"]').trigger('click')
    await wrapper.get('[data-testid="select-insumo-1"]').setValue('11')
    expect(wrapper.get('[data-testid="insumo-unidad-1"]').text()).toBe('g')
    await wrapper.get('[data-testid="input-cantidad-1"]').setValue('280')

    await wrapper.get('[data-testid="receta-modal"] form').trigger('submit')
    await flushPromises()

    expect(createSpy).toHaveBeenCalledWith({
      nombre: 'Nueva Amber 150 L',
      cervezaId: 1,
      litrosRendimiento: 150,
      insumos: [
        { insumoId: 10, cantidad: 35.5 },
        { insumoId: 11, cantidad: 280 },
      ],
    })
    expect(wrapper.find('[data-testid="receta-modal"]').exists()).toBe(false)
    expect(wrapper.text()).toContain('Nueva Amber 150 L')
  })

  it('blocks duplicate insumo selection immediately with visible feedback without calling backend', async () => {
    vi.spyOn(recetasApi, 'listCervezasActivas').mockResolvedValue([makeCervezaOption()])
    vi.spyOn(recetasApi, 'listInsumosActivos').mockResolvedValue([
      makeInsumoOption({ id: 10, nombre: 'Malta Pilsen', unidadMedida: 'kg' }),
      makeInsumoOption({ id: 11, nombre: 'Lúpulo Cascade', unidadMedida: 'g' }),
    ])
    vi.spyOn(recetasApi, 'listRecetas').mockResolvedValue([])
    const createSpy = vi.spyOn(recetasApi, 'createReceta')

    const { wrapper } = await mountView()
    await flushPromises()

    await wrapper.get('[data-testid="new-receta-btn"]').trigger('click')
    await wrapper.get('[data-testid="select-insumo-0"]').setValue('10')
    await wrapper.get('[data-testid="add-insumo-btn"]').trigger('click')

    // Attempt to select insumo 10 again on line 1
    const secondSelect = wrapper.get('[data-testid="select-insumo-1"]')
    await secondSelect.setValue('10')
    await flushPromises()

    expect(createSpy).not.toHaveBeenCalled()
    expect((secondSelect.element as HTMLSelectElement).value).toBe('')
    expect(wrapper.get('[data-testid="duplicate-insumo-error"]').text()).toContain('Malta Pilsen')
    expect(wrapper.get('[data-testid="duplicate-insumo-error"]').text()).toContain('otra línea')
  })

  it('edits a receta with multiple insumos and displays ProblemDetail on conflict', async () => {
    const original = makeReceta({
      id: 4,
      nombre: 'Amber Original',
      litrosRendimiento: 200,
      insumos: [
        { insumoId: 10, insumoNombre: 'Malta Pilsen', unidadMedida: 'kg', cantidad: 40 },
        { insumoId: 11, insumoNombre: 'Lúpulo Cascade', unidadMedida: 'g', cantidad: 300 },
      ],
    })
    const updated = makeReceta({
      id: 4,
      nombre: 'Amber Editada',
      litrosRendimiento: 220,
      insumos: [
        { insumoId: 10, insumoNombre: 'Malta Pilsen', unidadMedida: 'kg', cantidad: 45 },
        { insumoId: 12, insumoNombre: 'Levadura US-05', unidadMedida: 'unidad', cantidad: 2 },
      ],
    })

    vi.spyOn(recetasApi, 'listCervezasActivas').mockResolvedValue([makeCervezaOption()])
    vi.spyOn(recetasApi, 'listInsumosActivos').mockResolvedValue([
      makeInsumoOption({ id: 10, nombre: 'Malta Pilsen', unidadMedida: 'kg' }),
      makeInsumoOption({ id: 11, nombre: 'Lúpulo Cascade', unidadMedida: 'g' }),
      makeInsumoOption({ id: 12, nombre: 'Levadura US-05', unidadMedida: 'unidad' }),
    ])
    vi.spyOn(recetasApi, 'listRecetas').mockResolvedValue([original])
    const updateSpy = vi
      .spyOn(recetasApi, 'updateReceta')
      .mockRejectedValueOnce(
        new ApiError('Conflicto', 409, {
          title: 'Conflicto',
          status: 409,
          detail: 'Ya existe otra receta con ese nombre',
          errors: { nombre: 'Nombre duplicado' },
        }),
      )
      .mockResolvedValueOnce(updated)

    const { wrapper } = await mountView()
    await flushPromises()

    await wrapper.get('[data-testid="edit-btn-4"]').trigger('click')
    expect((wrapper.get('[data-testid="input-nombre"]').element as HTMLInputElement).value).toBe('Amber Original')
    expect((wrapper.get('[data-testid="select-insumo-0"]').element as HTMLSelectElement).value).toBe('10')
    expect((wrapper.get('[data-testid="select-insumo-1"]').element as HTMLSelectElement).value).toBe('11')

    await wrapper.get('[data-testid="input-nombre"]').setValue('Amber Editada')
    await wrapper.get('[data-testid="input-litros-rendimiento"]').setValue('220')
    await wrapper.get('[data-testid="input-cantidad-0"]').setValue('45')
    await wrapper.get('[data-testid="remove-insumo-btn-1"]').trigger('click')
    await wrapper.get('[data-testid="add-insumo-btn"]').trigger('click')
    await wrapper.get('[data-testid="select-insumo-1"]').setValue('12')
    await wrapper.get('[data-testid="input-cantidad-1"]').setValue('2')

    await wrapper.get('[data-testid="receta-modal"] form').trigger('submit')
    await flushPromises()

    expect(wrapper.find('[data-testid="receta-modal"]').exists()).toBe(true)
    expect(wrapper.get('[data-testid="modal-error"]').text()).toBe('Ya existe otra receta con ese nombre')
    expect(wrapper.get('[data-testid="error-nombre"]').text()).toBe('Nombre duplicado')

    await wrapper.get('[data-testid="receta-modal"] form').trigger('submit')
    await flushPromises()

    expect(updateSpy).toHaveBeenLastCalledWith(4, {
      nombre: 'Amber Editada',
      cervezaId: 1,
      litrosRendimiento: 220,
      insumos: [
        { insumoId: 10, cantidad: 45 },
        { insumoId: 12, cantidad: 2 },
      ],
    })
    expect(wrapper.find('[data-testid="receta-modal"]').exists()).toBe(false)
    expect(wrapper.get('[data-testid="receta-row-4"]').text()).toContain('Amber Editada')
    expect(wrapper.get('[data-testid="receta-row-4"]').text()).toContain('Levadura US-05')
  })

  it('toggles receta activa/inactiva state from table action button', async () => {
    const active = makeReceta({ id: 7, nombre: 'Receta Porter', activa: true })
    const inactive = makeReceta({ id: 7, nombre: 'Receta Porter', activa: false })

    vi.spyOn(recetasApi, 'listCervezasActivas').mockResolvedValue([makeCervezaOption()])
    vi.spyOn(recetasApi, 'listInsumosActivos').mockResolvedValue([makeInsumoOption()])
    vi.spyOn(recetasApi, 'listRecetas').mockResolvedValue([active])
    const estadoSpy = vi.spyOn(recetasApi, 'updateRecetaEstado').mockResolvedValue(inactive)

    const { wrapper } = await mountView()
    await flushPromises()

    const toggleBtn = wrapper.get('[data-testid="toggle-btn-7"]')
    expect(toggleBtn.text()).toBe('Desactivar')
    expect(wrapper.find('[data-testid="preparar-btn-7"]').exists()).toBe(true)

    await toggleBtn.trigger('click')
    await flushPromises()

    expect(estadoSpy).toHaveBeenCalledWith(7, false)
    expect(wrapper.get('[data-testid="toggle-btn-7"]').text()).toBe('Activar')
    expect(wrapper.get('[data-testid="estado-badge-7"]').text()).toBe('Inactiva')
    expect(wrapper.find('[data-testid="preparar-btn-7"]').exists()).toBe(false)
  })
})
