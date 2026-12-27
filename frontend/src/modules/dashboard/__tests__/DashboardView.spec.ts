import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'
import App from '@/App.vue'
import { ApiError } from '@/api/client'
import * as alertasApi from '@/modules/alertas/api'
import {
  AUTH_TOKEN_STORAGE_KEY,
  AUTH_USER_STORAGE_KEY,
  encodeBasicToken,
} from '@/stores/auth'
import * as dashboardApi from '../api'
import type { DashboardResumen } from '../types'
import DashboardView from '../views/DashboardView.vue'

const EXPECTED_MODULE_PATHS = [
  '/',
  '/stock',
  '/alertas',
  '/kardex',
  '/compras',
  '/produccion',
  '/barriles',
  '/ventas',
  '/insumos',
  '/cervezas',
  '/recetas',
]

function makeRouter() {
  return createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/', name: 'dashboard', component: DashboardView, meta: { title: 'Inicio', group: 'Resumen' } },
      { path: '/stock', name: 'stock', component: { template: '<div />' }, meta: { title: 'Inventario', group: 'Resumen' } },
      { path: '/alertas', name: 'alertas', component: { template: '<div />' }, meta: { title: 'Alertas', group: 'Resumen' } },
      { path: '/kardex', name: 'kardex', component: { template: '<div />' }, meta: { title: 'Movimientos', group: 'Resumen' } },
      { path: '/compras', name: 'compras', component: { template: '<div />' }, meta: { title: 'Compras', group: 'Día a día' } },
      { path: '/produccion', name: 'produccion', component: { template: '<div />' }, meta: { title: 'Producción', group: 'Día a día' } },
      { path: '/barriles', name: 'barriles', component: { template: '<div />' }, meta: { title: 'Barriles', group: 'Día a día' } },
      { path: '/ventas', name: 'ventas', component: { template: '<div />' }, meta: { title: 'Ventas', group: 'Día a día' } },
      { path: '/insumos', name: 'insumos', component: { template: '<div />' }, meta: { title: 'Insumos', group: 'Productos y recetas' } },
      { path: '/cervezas', name: 'cervezas', component: { template: '<div />' }, meta: { title: 'Cervezas', group: 'Productos y recetas' } },
      { path: '/recetas', name: 'recetas', component: { template: '<div />' }, meta: { title: 'Recetas', group: 'Productos y recetas' } },
    ],
  })
}

function makeResumen(overrides: Partial<DashboardResumen> = {}): DashboardResumen {
  return {
    totalAlertasActivas: 1,
    alertasActivas: [
      {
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
      },
    ],
    saldos: {
      insumos: [
        {
          id: 10,
          nombre: 'Malta Pilsen',
          unidadMedida: 'kg',
          stockActual: 5,
          stockMinimo: 10,
          activo: true,
          enAlerta: true,
          updatedAt: '2026-11-29T10:00:00Z',
        },
        {
          id: 11,
          nombre: 'Lúpulo Citra',
          unidadMedida: 'g',
          stockActual: 500,
          stockMinimo: 100,
          activo: true,
          enAlerta: false,
          updatedAt: '2026-11-29T10:00:00Z',
        },
      ],
      cervezas: [
        {
          id: 20,
          nombre: 'Murken Amber',
          estilo: 'Amber Ale',
          stockLitros: 150,
          activo: true,
          updatedAt: '2026-11-29T10:00:00Z',
        },
      ],
      barriles: [
        {
          id: 30,
          cervezaId: 20,
          cervezaNombre: 'Murken Amber',
          capacidadLitros: 20,
          cantidadLlenos: 3,
          litrosEquivalentes: 60,
          updatedAt: '2026-11-29T10:00:00Z',
        },
        {
          id: 31,
          cervezaId: 20,
          cervezaNombre: 'Murken Amber',
          capacidadLitros: 30,
          cantidadLlenos: 2,
          litrosEquivalentes: 60,
          updatedAt: '2026-11-29T10:00:00Z',
        },
        {
          id: 32,
          cervezaId: 20,
          cervezaNombre: 'Murken Amber',
          capacidadLitros: 50,
          cantidadLlenos: 1,
          litrosEquivalentes: 50,
          updatedAt: '2026-11-29T10:00:00Z',
        },
      ],
    },
    operacionesRecientes: [
      {
        id: 101,
        fecha: '2026-11-29T12:15:00Z',
        itemTipo: 'BARRIL',
        insumoId: null,
        cervezaId: 20,
        barrilStockId: 31,
        capacidadBarrilLitros: 30,
        itemNombre: 'Murken Amber',
        unidadMedida: 'barril',
        tipoMovimiento: 'ENTRADA',
        origenTipo: 'EMBARRILADO',
        origenId: 12,
        cantidad: 2,
        saldoResultante: 2,
        descripcion: 'Embarrilado desde tanque',
      },
      {
        id: 102,
        fecha: '2026-11-29T11:00:00Z',
        itemTipo: 'INSUMO',
        insumoId: 10,
        cervezaId: null,
        barrilStockId: null,
        capacidadBarrilLitros: null,
        itemNombre: 'Malta Pilsen',
        unidadMedida: 'kg',
        tipoMovimiento: 'SALIDA',
        origenTipo: 'ANULACION_EMBARRILADO',
        origenId: 5,
        cantidad: 25.5,
        saldoResultante: 5,
        descripcion: 'Ajuste de barrilado',
      },
    ],
    ...overrides,
  }
}

async function mountDashboardView() {
  const pinia = createPinia()
  setActivePinia(pinia)
  const router = makeRouter()
  await router.push('/')
  await router.isReady()

  return mount(DashboardView, {
    global: {
      plugins: [pinia, router],
    },
  })
}

describe('DashboardView', () => {
  beforeEach(() => {
    sessionStorage.clear()
    setActivePinia(createPinia())
    vi.restoreAllMocks()
  })

  afterEach(() => {
    sessionStorage.clear()
  })

  it('renders inverted pyramid with clickable KPIs, 4 quick actions, priority alerts with purchase link, es-CL formatting, and readable Kardex labels', async () => {
    const getSpy = vi.spyOn(dashboardApi, 'getDashboard').mockResolvedValue(makeResumen())

    const wrapper = await mountDashboardView()
    await flushPromises()

    expect(getSpy).toHaveBeenCalledWith(10)

    expect(wrapper.find('[data-testid="readonly-badge"]').exists()).toBe(false)
    expect(wrapper.text()).not.toContain('Solo lectura')

    // 4 clickable KPIs
    expect(wrapper.get('[data-testid="kpi-alertas"]').attributes('href')).toBe('/alertas')
    expect(wrapper.get('[data-testid="kpi-insumos"]').attributes('href')).toBe('/stock')
    expect(wrapper.get('[data-testid="kpi-granel"]').attributes('href')).toBe('/stock')
    expect(wrapper.get('[data-testid="kpi-barriles"]').attributes('href')).toBe('/barriles')

    expect(wrapper.get('[data-testid="kpi-litros-granel"]').text()).toBe('150 L')
    expect(wrapper.get('[data-testid="kpi-total-barriles"]').text()).toBe('6')
    expect(wrapper.get('[data-testid="kpi-litros-barriles"]').text()).toContain('170 L en total')

    // 4 quick operational actions (no repeated 11-module grid in Dashboard)
    expect(wrapper.find('[data-testid="dashboard-accesos"]').exists()).toBe(false)
    const quickBar = wrapper.get('[data-testid="dashboard-acciones-rapidas"]')
    const quickHrefs = quickBar.findAll('a').map((link) => link.attributes('href'))
    expect(quickHrefs).toEqual(['/compras', '/produccion', '/barriles', '/ventas'])

    // Inverted pyramid order: alerts before saldos, saldos before operaciones
    const html = wrapper.html()
    expect(html.indexOf('data-testid="dashboard-alertas"')).toBeLessThan(
      html.indexOf('data-testid="dashboard-saldos"'),
    )
    expect(html.indexOf('data-testid="dashboard-saldos"')).toBeLessThan(
      html.indexOf('data-testid="dashboard-operaciones"'),
    )

    // Priority active alerts with level bar and direct purchase link (no redundant Estado column)
    const alertasSection = wrapper.get('[data-testid="dashboard-alertas"]')
    expect(alertasSection.classes()).toContain('border-red-300')
    expect(alertasSection.findAll('thead th').map((th) => th.text())).toEqual([
      'Insumo',
      'Nivel',
      'Actual',
      'Mínimo',
      'Acción',
    ])
    expect(wrapper.get('[data-testid="alerta-nivel-bar-1"]').attributes('style')).toContain('50%')
    expect(wrapper.get('[data-testid="alerta-comprar-btn-1"]').attributes('href')).toBe(
      '/compras?insumoId=10',
    )

    const saldosSection = wrapper.get('[data-testid="dashboard-saldos"]')
    expect(saldosSection.get('[data-testid="saldos-insumos"]').text()).toContain('Malta Pilsen')
    expect(saldosSection.get('[data-testid="saldos-insumos"]').text()).toContain('Bajo mínimo')
    expect(saldosSection.get('[data-testid="saldos-insumos"]').text()).toContain('Bien')
    expect(saldosSection.get('[data-testid="saldos-cervezas"]').text()).toContain('150 L')

    const opsText = wrapper.get('[data-testid="dashboard-operaciones"]').text()
    expect(opsText).toContain('Embarrilado')
    expect(opsText).toContain('Murken Amber (30 L)')
    expect(opsText).toContain('Anulación embarrilado')
    expect(opsText).toContain('25,5 kg')
    expect(opsText).toContain('Entrada')
    expect(opsText).toContain('Salida')

    expect(wrapper.find('form').exists()).toBe(false)
    const lowerText = wrapper.text().toLowerCase()
    for (const forbidden of [
      'sucursal',
      'local',
      'bodega',
      'almacén',
      'lote',
      'botella',
      'lata',
      'vacío',
      'préstamo',
      'devolución',
      'orden',
      'kardex',
      'solo lectura',
    ]) {
      expect(lowerText).not.toContain(forbidden)
    }
  })

  it('shows positive state when there are zero active alerts', async () => {
    vi.spyOn(dashboardApi, 'getDashboard').mockResolvedValue(
      makeResumen({ totalAlertasActivas: 0, alertasActivas: [] }),
    )

    const wrapper = await mountDashboardView()
    await flushPromises()

    expect(wrapper.get('[data-testid="dashboard-alertas-ok"]').text()).toContain('Todo bien')
    expect(wrapper.find('[data-testid="dashboard-alertas-table"]').exists()).toBe(false)
  })

  it('reloads dashboard when changing operations limit or clicking Actualizar', async () => {
    const getSpy = vi
      .spyOn(dashboardApi, 'getDashboard')
      .mockResolvedValueOnce(makeResumen())
      .mockResolvedValueOnce(makeResumen({ totalAlertasActivas: 2 }))
      .mockResolvedValueOnce(makeResumen({ totalAlertasActivas: 0, alertasActivas: [] }))

    const wrapper = await mountDashboardView()
    await flushPromises()
    expect(getSpy).toHaveBeenNthCalledWith(1, 10)

    await wrapper.get('[data-testid="limite-operaciones-select"]').setValue('5')
    await flushPromises()
    expect(getSpy).toHaveBeenNthCalledWith(2, 5)
    expect(wrapper.get('[data-testid="kpi-alertas-count"]').text()).toBe('2')

    await wrapper.get('[data-testid="refresh-dashboard-btn"]').trigger('click')
    await flushPromises()
    expect(getSpy).toHaveBeenNthCalledWith(3, 5)
    expect(wrapper.get('[data-testid="kpi-alertas-count"]').text()).toBe('0')
  })

  it('displays ProblemDetail error banner when dashboard loading fails', async () => {
    vi.spyOn(dashboardApi, 'getDashboard').mockRejectedValue(
      new ApiError('Error', 503, {
        title: 'Servicio no disponible',
        status: 503,
        detail: 'No fue posible consultar el resumen operativo',
      }),
    )

    const wrapper = await mountDashboardView()
    await flushPromises()

    expect(wrapper.get('[data-testid="page-error"]').text()).toBe(
      'No fue posible consultar el resumen operativo',
    )
  })

  it('renders grouped Sidebar (3 groups, 11 modules), clean Topbar without health indicator, collapsible toggle, and alertas-badge in App.vue', async () => {
    sessionStorage.setItem(AUTH_TOKEN_STORAGE_KEY, encodeBasicToken('operador', 'test-pass'))
    sessionStorage.setItem(AUTH_USER_STORAGE_KEY, 'operador')

    vi.spyOn(dashboardApi, 'getDashboard').mockResolvedValue(makeResumen())
    vi.spyOn(alertasApi, 'fetchAlertasResumen').mockResolvedValue({ totalActivas: 1 })

    const pinia = createPinia()
    setActivePinia(pinia)
    const router = makeRouter()
    await router.push('/')
    await router.isReady()

    const wrapper = mount(App, {
      global: {
        plugins: [pinia, router],
      },
    })
    await flushPromises()

    // Thin topbar without duplicating the 11 nav links or showing Murken ERP
    const header = wrapper.get('header')
    expect(header.get('[data-testid="topbar-route-title"]').text()).toBe('Inicio')
    expect(header.text()).toContain('Murken')
    expect(header.text()).not.toContain('Murken ERP')
    expect(header.findAll('nav a')).toHaveLength(0)

    // Sidebar with 3 groups and exactly 11 module links
    const sidebar = wrapper.get('[data-testid="app-sidebar"]')
    expect(sidebar.find('[data-testid="sidebar-group-Resumen"]').exists()).toBe(true)
    expect(sidebar.find('[data-testid="sidebar-group-Día a día"]').exists()).toBe(true)
    expect(sidebar.find('[data-testid="sidebar-group-Productos y recetas"]').exists()).toBe(true)

    const sidebarHrefs = sidebar.findAll('nav a').map((link) => link.attributes('href'))
    expect(sidebarHrefs).toEqual(EXPECTED_MODULE_PATHS)
    expect(sidebar.get('[data-testid="sidebar-alertas-badge"]').text()).toBe('1')

    // Collapsible toggle on desktop (>= 1024px)
    expect(sidebar.attributes('data-collapsed')).toBe('false')
    await header.get('[data-testid="sidebar-toggle"]').trigger('click')
    expect(sidebar.attributes('data-collapsed')).toBe('true')
    await header.get('[data-testid="sidebar-toggle"]').trigger('click')
    expect(sidebar.attributes('data-collapsed')).toBe('false')

    // Mobile drawer toggle (< 1024px) and backdrop close
    const originalWidth = window.innerWidth
    Object.defineProperty(window, 'innerWidth', { configurable: true, value: 375 })
    try {
      expect(wrapper.find('[data-testid="sidebar-backdrop"]').exists()).toBe(false)
      await header.get('[data-testid="sidebar-toggle"]').trigger('click')
      expect(wrapper.find('[data-testid="sidebar-backdrop"]').exists()).toBe(true)
      await wrapper.get('[data-testid="sidebar-backdrop"]').trigger('click')
      expect(wrapper.find('[data-testid="sidebar-backdrop"]').exists()).toBe(false)
    } finally {
      Object.defineProperty(window, 'innerWidth', { configurable: true, value: originalWidth })
    }

    // No technical health indicator & alertas badge present
    expect(wrapper.find('[data-testid="system-health-indicator"]').exists()).toBe(false)
    expect(wrapper.text()).not.toContain('Backend: UP')
    expect(wrapper.text()).not.toContain('BD: UP')
    expect(wrapper.get('[data-testid="alertas-badge"]').text()).toBe('1')
  })
})
