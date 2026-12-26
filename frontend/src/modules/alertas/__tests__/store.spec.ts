import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { ApiError } from '@/api/client'
import * as alertasApi from '../api'
import { useAlertasStore } from '../store'
import type { AlertaStock } from '../types'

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

describe('useAlertasStore', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.restoreAllMocks()
  })

  it('loads alertas filtering by ACTIVA, RESUELTA, and TODAS', async () => {
    const activa = makeAlerta({ id: 1, estado: 'ACTIVA' })
    const resuelta = makeAlerta({
      id: 2,
      insumoId: 11,
      insumoNombre: 'Lúpulo Cascade',
      unidadMedida: 'g',
      estado: 'RESUELTA',
      stockActualMomento: 500,
      stockMinimoMomento: 250,
      stockActual: 500,
      stockMinimo: 250,
      resueltaEn: '2026-11-29T12:00:00Z',
    })

    const listSpy = vi
      .spyOn(alertasApi, 'listAlertas')
      .mockResolvedValueOnce([activa])
      .mockResolvedValueOnce([resuelta])
      .mockResolvedValueOnce([activa, resuelta])

    const store = useAlertasStore()
    expect(store.estadoFiltro).toBe('ACTIVA')

    await store.cargarAlertas()
    expect(listSpy).toHaveBeenLastCalledWith('ACTIVA')
    expect(store.estadoFiltro).toBe('ACTIVA')
    expect(store.alertas).toEqual([activa])
    expect(store.loading).toBe(false)
    expect(store.error).toBeNull()

    await store.cargarAlertas('RESUELTA')
    expect(listSpy).toHaveBeenLastCalledWith('RESUELTA')
    expect(store.estadoFiltro).toBe('RESUELTA')
    expect(store.alertas).toEqual([resuelta])

    await store.cargarAlertas('TODAS')
    expect(listSpy).toHaveBeenLastCalledWith('TODAS')
    expect(store.estadoFiltro).toBe('TODAS')
    expect(store.alertas).toEqual([activa, resuelta])
  })

  it('refreshes resumen updating totalActivas', async () => {
    const resumenSpy = vi
      .spyOn(alertasApi, 'fetchAlertasResumen')
      .mockResolvedValueOnce({ totalActivas: 3 })
      .mockResolvedValueOnce({ totalActivas: 0 })

    const store = useAlertasStore()
    expect(store.totalActivas).toBe(0)

    await store.refrescarResumen()
    expect(resumenSpy).toHaveBeenCalledTimes(1)
    expect(store.totalActivas).toBe(3)
    expect(store.error).toBeNull()

    await store.refrescarResumen()
    expect(resumenSpy).toHaveBeenCalledTimes(2)
    expect(store.totalActivas).toBe(0)
  })

  it('captures ApiError ProblemDetail on cargarAlertas and refrescarResumen without throwing', async () => {
    vi.spyOn(alertasApi, 'listAlertas').mockRejectedValue(
      new ApiError('Solicitud inválida', 400, {
        title: 'Parámetro inválido',
        status: 400,
        detail: 'Estado de alerta no soportado',
      }),
    )

    const store = useAlertasStore()
    await store.cargarAlertas('ACTIVA')

    expect(store.error).toBe('Estado de alerta no soportado')
    expect(store.loading).toBe(false)

    vi.spyOn(alertasApi, 'fetchAlertasResumen').mockRejectedValue(
      new ApiError('Error interno', 500, {
        title: 'Error de servidor',
        status: 500,
        detail: 'No se pudo calcular el resumen de alertas',
      }),
    )

    await expect(store.refrescarResumen()).resolves.toBeUndefined()
    // refrescarResumen es silencioso: no debe contaminar alertasStore.error
    expect(store.error).toBe('Estado de alerta no soportado')
  })
})
