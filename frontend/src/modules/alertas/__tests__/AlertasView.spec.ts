import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'
import App from '@/App.vue'
import { ApiError } from '@/api/client'
import {
  AUTH_TOKEN_STORAGE_KEY,
  AUTH_USER_STORAGE_KEY,
  encodeBasicToken,
} from '@/stores/auth'
import * as alertasApi from '../api'
import { useAlertasStore } from '../store'
import type { AlertaStock } from '../types'
import AlertasView from '../views/AlertasView.vue'

function makeAlerta(overrides: Partial<AlertaStock> = {}): AlertaStock {
  return {
    id: 1,
    insumoId: 10,
    insumoNombre: 'Malta Pilsen',
    unidadMedida: 'kg',
    insumoActivo: true,
    estado: 'ACTIVA',
    stockActualMomento: 5,
    stockMinimoMomento: 10,
    stockActual: 5,
    stockMinimo: 10,
    creadaEn: '2026-11-29T10:00:00Z',
    resueltaEn: null,
    ...overrides,
  }
}

function mountView() {
  return mount(AlertasView, {
    global: {
      plugins: [createPinia()],
    },
  })
}

describe('AlertasView', () => {
  beforeEach(() => {
    sessionStorage.clear()
    setActivePinia(createPinia())
    vi.restoreAllMocks()
  })

  afterEach(() => {
    sessionStorage.clear()
  })

  it('renders active and resolved alerts in read-only mode with es-CL formatting and inactive insumo indicator', async () => {
    vi.spyOn(alertasApi, 'fetchAlertasResumen').mockResolvedValue({ totalActivas: 1 })
    const listSpy = vi.spyOn(alertasApi, 'listAlertas').mockResolvedValue([
      makeAlerta({
        id: 1,
        insumoNombre: 'Malta Pilsen',
        unidadMedida: 'kg',
        insumoActivo: true,
        estado: 'ACTIVA',
        stockActual: 5,
        stockActualMomento: 5,
        stockMinimo: 10,
        stockMinimoMomento: 10,
        resueltaEn: null,
      }),
      makeAlerta({
        id: 2,
        insumoId: 12,
        insumoNombre: 'Lúpulo Citra',
        unidadMedida: 'g',
        insumoActivo: false,
        estado: 'RESUELTA',
        stockActual: 150.5,
        stockActualMomento: 120,
        stockMinimo: 100,
        stockMinimoMomento: 100,
        creadaEn: '2026-11-28T09:00:00Z',
        resueltaEn: '2026-11-29T11:30:00Z',
      }),
    ])

    const wrapper = mountView()
    await flushPromises()

    expect(listSpy).toHaveBeenCalledWith('ACTIVA')
    expect(wrapper.find('[data-testid="readonly-badge"]').exists()).toBe(false)
    expect(wrapper.text()).not.toContain('Solo lectura')
    expect(wrapper.get('[data-testid="resumen-activas"]').text()).toContain('1')

    const tableText = wrapper.get('[data-testid="alertas-table"]').text()
    expect(tableText).toContain('Malta Pilsen')
    expect(tableText).toContain('5')
    expect(tableText).toContain('10')
    expect(wrapper.get('[data-testid="estado-badge-1"]').text()).toBe('Activa')
    expect(wrapper.get('[data-testid="estado-badge-1"]').classes()).toContain('bg-red-100')
    expect(wrapper.get('[data-testid="alerta-row-1"]').text()).toContain('—')

    expect(tableText).toContain('Lúpulo Citra')
    expect(tableText).toContain('150,5')
    expect(tableText).toContain('120')
    expect(tableText).toContain('100')
    expect(wrapper.get('[data-testid="insumo-inactivo-badge-2"]').text()).toBe('Insumo inactivo')
    expect(wrapper.get('[data-testid="estado-badge-2"]').text()).toBe('Resuelta')
    expect(wrapper.get('[data-testid="estado-badge-2"]').classes()).toContain('bg-emerald-100')
    expect(wrapper.get('[data-testid="alerta-row-2"]').text()).not.toContain('—')

    const textLower = wrapper.text().toLowerCase()
    expect(wrapper.find('form').exists()).toBe(false)
    expect(textLower).not.toContain('crear alerta')
    expect(textLower).not.toContain('cerrar alerta')
    expect(textLower).not.toContain('resolver')
    expect(textLower).not.toContain('bodega')
    expect(textLower).not.toContain('sucursal')
    expect(textLower).not.toContain('lote')
  })

  it('switches between ACTIVA, RESUELTA, and TODAS filters and refreshes on Actualizar', async () => {
    const resumenSpy = vi
      .spyOn(alertasApi, 'fetchAlertasResumen')
      .mockResolvedValueOnce({ totalActivas: 1 })
      .mockResolvedValueOnce({ totalActivas: 2 })
    const listSpy = vi.spyOn(alertasApi, 'listAlertas').mockResolvedValue([makeAlerta()])

    const wrapper = mountView()
    await flushPromises()

    expect(listSpy).toHaveBeenLastCalledWith('ACTIVA')
    expect(resumenSpy).toHaveBeenCalledTimes(1)

    await wrapper.get('[data-testid="filter-RESUELTA"]').trigger('click')
    await flushPromises()
    expect(listSpy).toHaveBeenLastCalledWith('RESUELTA')

    await wrapper.get('[data-testid="filter-TODAS"]').trigger('click')
    await flushPromises()
    expect(listSpy).toHaveBeenLastCalledWith('TODAS')

    await wrapper.get('[data-testid="filter-ACTIVA"]').trigger('click')
    await flushPromises()
    expect(listSpy).toHaveBeenLastCalledWith('ACTIVA')

    await wrapper.get('[data-testid="refresh-alertas-btn"]').trigger('click')
    await flushPromises()
    expect(listSpy).toHaveBeenLastCalledWith('ACTIVA')
    expect(resumenSpy).toHaveBeenCalledTimes(2)
    expect(wrapper.get('[data-testid="resumen-activas"]').text()).toContain('2')
  })

  it('displays ProblemDetail error message when loading alerts fails', async () => {
    vi.spyOn(alertasApi, 'fetchAlertasResumen').mockResolvedValue({ totalActivas: 0 })
    vi.spyOn(alertasApi, 'listAlertas').mockRejectedValue(
      new ApiError('Error', 400, {
        title: 'Error de consulta',
        status: 400,
        detail: 'No se pudo consultar el historial de alertas',
      }),
    )

    const wrapper = mountView()
    await flushPromises()

    expect(wrapper.get('[data-testid="page-error"]').text()).toBe(
      'No se pudo consultar el historial de alertas',
    )
  })

  it('renders global alertas-badge in App.vue and updates when totalActivas changes', async () => {
    sessionStorage.setItem(AUTH_TOKEN_STORAGE_KEY, encodeBasicToken('operador', 'test-pass'))
    sessionStorage.setItem(AUTH_USER_STORAGE_KEY, 'operador')

    vi.spyOn(alertasApi, 'fetchAlertasResumen')
      .mockResolvedValueOnce({ totalActivas: 4 })
      .mockResolvedValueOnce({ totalActivas: 1 })
    vi.spyOn(alertasApi, 'listAlertas').mockResolvedValue([])

    const pinia = createPinia()
    setActivePinia(pinia)

    const router = createRouter({
      history: createMemoryHistory(),
      routes: [
        { path: '/', name: 'dashboard', component: { template: '<div />' } },
        { path: '/stock', name: 'stock', component: { template: '<div />' } },
        { path: '/alertas', name: 'alertas', component: AlertasView },
        { path: '/kardex', name: 'kardex', component: { template: '<div />' } },
        { path: '/compras', name: 'compras', component: { template: '<div />' } },
        { path: '/produccion', name: 'produccion', component: { template: '<div />' } },
        { path: '/barriles', name: 'barriles', component: { template: '<div />' } },
        { path: '/ventas', name: 'ventas', component: { template: '<div />' } },
        { path: '/insumos', name: 'insumos', component: { template: '<div />' } },
        { path: '/cervezas', name: 'cervezas', component: { template: '<div />' } },
        { path: '/recetas', name: 'recetas', component: { template: '<div />' } },
      ],
    })
    await router.push('/')
    await router.isReady()

    const wrapper = mount(App, {
      global: {
        plugins: [pinia, router],
      },
    })
    await flushPromises()

    const badge = wrapper.get('[data-testid="alertas-badge"]')
    expect(badge.text()).toBe('4')
    expect(badge.classes()).toContain('bg-red-600')

    const alertasStore = useAlertasStore()
    await alertasStore.refrescarResumen()
    await flushPromises()

    expect(wrapper.get('[data-testid="alertas-badge"]').text()).toBe('1')
  })
})
