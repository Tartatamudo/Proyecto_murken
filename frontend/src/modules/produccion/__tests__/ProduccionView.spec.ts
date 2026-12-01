import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'
import { ApiError } from '@/api/client'
import * as alertasApi from '@/modules/alertas/api'
import { useAlertasStore } from '@/modules/alertas/store'
import { useToastStore } from '@/stores/toast'
import * as produccionApi from '../api'
import type {
  FaltanteInsumo,
  PrevisualizacionProduccion,
  Produccion,
  RecetaActivaOption,
} from '../types'
import ProduccionView from '../views/ProduccionView.vue'

function makeRecetaActiva(overrides: Partial<RecetaActivaOption> = {}): RecetaActivaOption {
  return {
    id: 3,
    nombre: 'Receta IPA 150 L',
    cervezaId: 7,
    cervezaNombre: 'Murken IPA',
    litrosRendimiento: 150,
    activa: true,
    insumos: [
      {
        insumoId: 10,
        insumoNombre: 'Malta Pale',
        unidadMedida: 'kg',
        cantidad: 35,
      },
      {
        insumoId: 12,
        insumoNombre: 'Lúpulo Citra',
        unidadMedida: 'g',
        cantidad: 400,
      },
    ],
    ...overrides,
  }
}

function makePrevisualizacion(
  overrides: Partial<PrevisualizacionProduccion> = {},
): PrevisualizacionProduccion {
  return {
    recetaId: 3,
    recetaNombre: 'Receta IPA 150 L',
    recetaActiva: true,
    cervezaId: 7,
    cervezaNombre: 'Murken IPA',
    litrosRendimiento: 150,
    puedePreparar: true,
    insumos: [
      {
        insumoId: 10,
        nombre: 'Malta Pale',
        unidadMedida: 'kg',
        requerido: 35,
        disponible: 80,
        faltante: 0,
        suficiente: true,
      },
      {
        insumoId: 12,
        nombre: 'Lúpulo Citra',
        unidadMedida: 'g',
        requerido: 400,
        disponible: 600,
        faltante: 0,
        suficiente: true,
      },
    ],
    faltantes: [],
    ...overrides,
  }
}

function makeProduccion(overrides: Partial<Produccion> = {}): Produccion {
  return {
    id: 50,
    recetaId: 3,
    recetaNombre: 'Receta IPA 150 L',
    cervezaId: 7,
    cervezaNombre: 'Murken IPA',
    litrosProducidos: 150,
    stockCervezaResultante: 250,
    fecha: '2026-11-29T07:30:00Z',
    observacion: 'Cocción fresca',
    insumos: [
      {
        insumoId: 10,
        insumoNombre: 'Malta Pale',
        unidadMedida: 'kg',
        cantidadConsumida: 35,
      },
      {
        insumoId: 12,
        insumoNombre: 'Lúpulo Citra',
        unidadMedida: 'g',
        cantidadConsumida: 400,
      },
    ],
    createdAt: '2026-11-29T07:30:00Z',
    ...overrides,
  }
}

async function mountView(initialPath = '/produccion') {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/produccion', name: 'produccion', component: ProduccionView },
      { path: '/recetas', name: 'recetas', component: { template: '<div />' } },
      { path: '/compras', name: 'compras', component: { template: '<div />' } },
    ],
  })
  await router.push(initialPath)
  await router.isReady()

  const pinia = createPinia()
  setActivePinia(pinia)

  const wrapper = mount(ProduccionView, {
    global: {
      plugins: [pinia, router],
    },
  })

  return { wrapper, router }
}

describe('ProduccionView', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.restoreAllMocks()
  })

  it('shows guided empty state with direct link to /recetas when there are no active recipes', async () => {
    vi.spyOn(produccionApi, 'listRecetasActivas').mockResolvedValue([])
    vi.spyOn(produccionApi, 'listProducciones').mockResolvedValue([])

    const { wrapper } = await mountView('/produccion')
    await flushPromises()

    const emptyGuide = wrapper.get('[data-testid="recetas-activas-empty"]')
    expect(emptyGuide.text()).toContain('No hay recetas activas')
    expect(emptyGuide.get('[data-testid="empty-recetas-link"]').attributes('href')).toBe('/recetas')
  })

  it('preselects recipe from ?recetaId query param and shows guided preview panel', async () => {
    const receta = makeRecetaActiva({ id: 3 })
    const preview = makePrevisualizacion({ recetaId: 3 })

    vi.spyOn(produccionApi, 'listRecetasActivas').mockResolvedValue([receta])
    vi.spyOn(produccionApi, 'listProducciones').mockResolvedValue([])
    const previewSpy = vi.spyOn(produccionApi, 'previsualizarProduccion').mockResolvedValue(preview)

    const { wrapper } = await mountView('/produccion?recetaId=3')
    await flushPromises()

    const selectEl = wrapper.get('[data-testid="select-receta"]').element as HTMLSelectElement
    expect(selectEl.value).toBe('3')
    expect(previewSpy).toHaveBeenCalledWith(3)
    expect(wrapper.get('[data-testid="previsualizacion-panel"]').text()).toContain('Receta IPA 150 L')
    expect(wrapper.get('[data-testid="preview-insumo-row-10"]').text()).toContain('Malta Pale')
    expect(wrapper.get('[data-testid="preview-insumo-row-12"]').text()).toContain('Lúpulo Citra')
  })

  it('prepares production successfully (201), emits toast, updates historial in es-CL and refreshes alertas', async () => {
    const receta = makeRecetaActiva({ id: 3 })
    const preview = makePrevisualizacion({ recetaId: 3 })
    const created = makeProduccion({ id: 51, observacion: 'Cocción turno tarde' })

    vi.spyOn(produccionApi, 'listRecetasActivas').mockResolvedValue([receta])
    const listSpy = vi
      .spyOn(produccionApi, 'listProducciones')
      .mockResolvedValueOnce([])
      .mockResolvedValueOnce([created])
    vi.spyOn(produccionApi, 'previsualizarProduccion').mockResolvedValue(preview)
    const prepararSpy = vi.spyOn(produccionApi, 'prepararProduccion').mockResolvedValue(created)
    const alertasSpy = vi
      .spyOn(alertasApi, 'fetchAlertasResumen')
      .mockResolvedValue({ totalActivas: 2 })

    const { wrapper } = await mountView('/produccion?recetaId=3')
    await flushPromises()

    const alertasStore = useAlertasStore()
    const toastStore = useToastStore()
    const refrescarSpy = vi.spyOn(alertasStore, 'refrescarResumen')

    await wrapper.get('[data-testid="input-observacion"]').setValue('Cocción turno tarde')
    await wrapper.get('[data-testid="preparar-btn"]').trigger('submit')
    await flushPromises()

    expect(wrapper.find('[data-testid="confirmar-preparar-modal"]').exists()).toBe(true)
    expect(prepararSpy).not.toHaveBeenCalled()

    await wrapper.get('[data-testid="confirmar-preparar-btn"]').trigger('click')
    await flushPromises()

    expect(prepararSpy).toHaveBeenCalledWith({
      recetaId: 3,
      observacion: 'Cocción turno tarde',
    })
    expect(refrescarSpy).toHaveBeenCalledTimes(1)
    expect(alertasSpy).toHaveBeenCalledTimes(1)
    expect(listSpy).toHaveBeenCalledTimes(2)
    expect(toastStore.toasts.some((t) => t.type === 'success' && t.message.includes('Producción #51'))).toBe(true)

    const successBanner = wrapper.get('[data-testid="produccion-success"]')
    expect(successBanner.text()).toContain('150 L')
    expect(successBanner.text()).toContain('250 L')

    const row = wrapper.get('[data-testid="produccion-row-51"]')
    expect(row.text()).toContain('Receta IPA 150 L')
    expect(row.text()).toContain('Murken IPA')
    expect(row.text()).toContain('+150 L')
    expect(row.text()).toContain('Malta Pale')
    expect(row.text()).toContain('35 kg')
    expect(row.text()).toContain('Cocción turno tarde')
  })

  it('renders detailed faltantes table on HTTP 409 without losing recipe selection', async () => {
    const receta = makeRecetaActiva({ id: 3 })
    const preview = makePrevisualizacion({
      recetaId: 3,
      puedePreparar: false,
      insumos: [
        {
          insumoId: 10,
          nombre: 'Malta Pale',
          unidadMedida: 'kg',
          requerido: 35,
          disponible: 20,
          faltante: 15,
          suficiente: false,
        },
        {
          insumoId: 12,
          nombre: 'Lúpulo Citra',
          unidadMedida: 'g',
          requerido: 400,
          disponible: 150,
          faltante: 250,
          suficiente: false,
        },
      ],
      faltantes: [
        {
          insumoId: 10,
          nombre: 'Malta Pale',
          unidadMedida: 'kg',
          requerido: 35,
          disponible: 20,
          faltante: 15,
        },
        {
          insumoId: 12,
          nombre: 'Lúpulo Citra',
          unidadMedida: 'g',
          requerido: 400,
          disponible: 150,
          faltante: 250,
        },
      ],
    })

    const faltantes409: FaltanteInsumo[] = [
      {
        insumoId: 10,
        nombre: 'Malta Pale',
        unidadMedida: 'kg',
        requerido: 35,
        disponible: 20,
        faltante: 15,
      },
      {
        insumoId: 12,
        nombre: 'Lúpulo Citra',
        unidadMedida: 'g',
        requerido: 400,
        disponible: 150,
        faltante: 250,
      },
    ]

    vi.spyOn(produccionApi, 'listRecetasActivas').mockResolvedValue([receta])
    vi.spyOn(produccionApi, 'listProducciones').mockResolvedValue([])
    vi.spyOn(produccionApi, 'previsualizarProduccion').mockResolvedValue(preview)
    const prepararSpy = vi.spyOn(produccionApi, 'prepararProduccion').mockRejectedValue(
      new ApiError('Insumos insuficientes', 409, {
        title: 'Insumos insuficientes',
        status: 409,
        detail: 'Stock insuficiente para completar la receta.',
        faltantes: faltantes409,
      } as ApiError['problem']),
    )

    const { wrapper } = await mountView('/produccion')
    await flushPromises()

    await wrapper.get('[data-testid="select-receta"]').setValue('3')
    await flushPromises()

    const prepararBtn = wrapper.get('[data-testid="preparar-btn"]')
    expect((prepararBtn.element as HTMLButtonElement).disabled).toBe(false)

    await prepararBtn.trigger('submit')
    await flushPromises()
    await wrapper.get('[data-testid="confirmar-preparar-btn"]').trigger('click')
    await flushPromises()

    expect(prepararSpy).toHaveBeenCalledWith({ recetaId: 3, observacion: null })

    // Recipe selection remains intact
    expect((wrapper.get('[data-testid="select-receta"]').element as HTMLSelectElement).value).toBe('3')

    const tablaFaltantes = wrapper.get('[data-testid="tabla-faltantes"]')
    const row10 = tablaFaltantes.get('[data-testid="faltante-row-10"]')
    expect(row10.text()).toContain('Malta Pale')
    expect(row10.text()).toContain('35 kg')
    expect(row10.text()).toContain('20 kg')
    expect(row10.text()).toContain('15 kg')
    expect(row10.get('[data-testid="faltante-comprar-btn-10"]').attributes('href')).toBe(
      '/compras?insumoId=10&cantidad=15',
    )

    const row12 = tablaFaltantes.get('[data-testid="faltante-row-12"]')
    expect(row12.text()).toContain('Lúpulo Citra')
    expect(row12.text()).toContain('400 g')
    expect(row12.text()).toContain('150 g')
    expect(row12.text()).toContain('250 g')
  })

  it('filters historial by receta, cerveza and dates and clears filters', async () => {
    const receta = makeRecetaActiva({ id: 3, cervezaId: 7 })
    vi.spyOn(produccionApi, 'listRecetasActivas').mockResolvedValue([receta])
    const listSpy = vi
      .spyOn(produccionApi, 'listProducciones')
      .mockResolvedValue([makeProduccion()])

    const { wrapper } = await mountView('/produccion')
    await flushPromises()
    expect(listSpy).toHaveBeenCalledTimes(1)

    await wrapper.get('[data-testid="filter-receta"]').setValue('3')
    await flushPromises()
    expect(listSpy).toHaveBeenLastCalledWith({ recetaId: 3 })

    await wrapper.get('[data-testid="filter-cerveza"]').setValue('7')
    await flushPromises()
    expect(listSpy).toHaveBeenLastCalledWith({ recetaId: 3, cervezaId: 7 })

    await wrapper.get('[data-testid="filter-desde"]').setValue('2026-11-01')
    await wrapper.get('[data-testid="filter-hasta"]').setValue('2026-11-30')
    await flushPromises()
    expect(listSpy).toHaveBeenLastCalledWith({
      recetaId: 3,
      cervezaId: 7,
      desde: '2026-11-01',
      hasta: '2026-11-30',
    })

    await wrapper.get('[data-testid="clear-filters-btn"]').trigger('click')
    await flushPromises()
    expect(listSpy).toHaveBeenLastCalledWith({})
  })

  it('opens confirmation modal and does not call prepararProduccion if cancelled', async () => {
    const receta = makeRecetaActiva({ id: 3 })
    const preview = makePrevisualizacion({ recetaId: 3 })

    vi.spyOn(produccionApi, 'listRecetasActivas').mockResolvedValue([receta])
    vi.spyOn(produccionApi, 'listProducciones').mockResolvedValue([])
    vi.spyOn(produccionApi, 'previsualizarProduccion').mockResolvedValue(preview)
    const prepararSpy = vi.spyOn(produccionApi, 'prepararProduccion')

    const { wrapper } = await mountView('/produccion?recetaId=3')
    await flushPromises()

    await wrapper.get('[data-testid="preparar-btn"]').trigger('submit')
    await flushPromises()

    expect(wrapper.find('[data-testid="confirmar-preparar-modal"]').exists()).toBe(true)
    await wrapper.get('[data-testid="cancelar-preparar-btn"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-testid="confirmar-preparar-modal"]').exists()).toBe(false)
    expect(prepararSpy).not.toHaveBeenCalled()
  })
})
