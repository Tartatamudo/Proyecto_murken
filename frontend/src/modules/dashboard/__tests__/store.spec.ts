import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { ApiError } from '@/api/client'
import { useAlertasStore } from '@/modules/alertas/store'
import * as dashboardApi from '../api'
import { useDashboardStore } from '../store'
import type { DashboardResumen } from '../types'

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
      ],
      cervezas: [
        {
          id: 20,
          nombre: 'Murken Amber',
          estilo: 'Amber Ale',
          stockLitros: 120.5,
          activo: true,
          updatedAt: '2026-11-29T10:00:00Z',
        },
        {
          id: 21,
          nombre: 'Murken Stout',
          estilo: 'Stout',
          stockLitros: 79.5,
          activo: true,
          updatedAt: '2026-11-29T10:00:00Z',
        },
      ],
      barriles: [
        {
          id: 30,
          cervezaId: 20,
          cervezaNombre: 'Murken Amber',
          capacidadLitros: 30,
          cantidadLlenos: 4,
          litrosEquivalentes: 120,
          updatedAt: '2026-11-29T10:00:00Z',
        },
        {
          id: 31,
          cervezaId: 21,
          cervezaNombre: 'Murken Stout',
          capacidadLitros: 50,
          cantidadLlenos: 2,
          litrosEquivalentes: 100,
          updatedAt: '2026-11-29T10:00:00Z',
        },
      ],
    },
    operacionesRecientes: [
      {
        id: 100,
        fecha: '2026-11-29T12:00:00Z',
        itemTipo: 'BARRIL',
        insumoId: null,
        cervezaId: 20,
        barrilStockId: 30,
        capacidadBarrilLitros: 30,
        itemNombre: 'Murken Amber',
        unidadMedida: 'barril',
        tipoMovimiento: 'ENTRADA',
        origenTipo: 'EMBARRILADO',
        origenId: 7,
        cantidad: 2,
        saldoResultante: 4,
        descripcion: 'Embarrilado estándar',
      },
    ],
    ...overrides,
  }
}

describe('useDashboardStore', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.restoreAllMocks()
  })

  it('loads dashboard with default limit 10, computes totals, and syncs alertasStore', async () => {
    const resumen = makeResumen()
    const spy = vi.spyOn(dashboardApi, 'getDashboard').mockResolvedValue(resumen)

    const store = useDashboardStore()
    const alertasStore = useAlertasStore()

    expect(store.saldos).toEqual({ insumos: [], cervezas: [], barriles: [] })
    expect(store.totalAlertasActivas).toBe(0)

    await store.cargarDashboard()

    expect(spy).toHaveBeenCalledWith(10)
    expect(store.limiteOperaciones).toBe(10)
    expect(store.totalAlertasActivas).toBe(1)
    expect(store.alertasActivas).toHaveLength(1)
    expect(store.totalLitrosGranel).toBe(200)
    expect(store.totalBarrilesLlenos).toBe(6)
    expect(store.totalLitrosEnBarriles).toBe(220)
    expect(store.operacionesRecientes).toHaveLength(1)

    expect(alertasStore.totalActivas).toBe(1)
    expect(alertasStore.alertas).toEqual(resumen.alertasActivas)
  })

  it('updates limiteOperaciones when custom limit 5 is passed and preserves non-ACTIVA alertas filter', async () => {
    const resumen = makeResumen({ totalAlertasActivas: 3 })
    const spy = vi.spyOn(dashboardApi, 'getDashboard').mockResolvedValue(resumen)

    const store = useDashboardStore()
    const alertasStore = useAlertasStore()
    alertasStore.estadoFiltro = 'RESUELTA'
    alertasStore.alertas = []

    await store.cargarDashboard(5)

    expect(spy).toHaveBeenCalledWith(5)
    expect(store.limiteOperaciones).toBe(5)
    expect(alertasStore.totalActivas).toBe(3)
    expect(alertasStore.alertas).toEqual([])
  })

  it('captures ApiError ProblemDetail detail message on failure', async () => {
    vi.spyOn(dashboardApi, 'getDashboard').mockRejectedValue(
      new ApiError('Error HTTP 500', 500, {
        title: 'Error interno',
        status: 500,
        detail: 'No se pudo consolidar el dashboard operativo',
      }),
    )

    const store = useDashboardStore()
    await store.cargarDashboard()

    expect(store.error).toBe('No se pudo consolidar el dashboard operativo')
    expect(store.loading).toBe(false)
  })
})
