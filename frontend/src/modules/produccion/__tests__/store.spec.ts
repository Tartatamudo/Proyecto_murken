import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { ApiError } from '@/api/client'
import * as alertasApi from '@/modules/alertas/api'
import { useAlertasStore } from '@/modules/alertas/store'
import * as produccionApi from '../api'
import { useProduccionStore } from '../store'
import type {
  FaltanteInsumo,
  PrevisualizacionProduccion,
  Produccion,
  RecetaActivaOption,
} from '../types'

function makeRecetaActiva(overrides: Partial<RecetaActivaOption> = {}): RecetaActivaOption {
  return {
    id: 1,
    nombre: 'Receta Amber Ale 200 L',
    cervezaId: 5,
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
    ...overrides,
  }
}

function makePrevisualizacion(
  overrides: Partial<PrevisualizacionProduccion> = {},
): PrevisualizacionProduccion {
  return {
    recetaId: 1,
    recetaNombre: 'Receta Amber Ale 200 L',
    recetaActiva: true,
    cervezaId: 5,
    cervezaNombre: 'Murken Amber Ale',
    litrosRendimiento: 200,
    puedePreparar: true,
    insumos: [
      {
        insumoId: 10,
        nombre: 'Malta Pilsen',
        unidadMedida: 'kg',
        requerido: 42.5,
        disponible: 100,
        faltante: 0,
        suficiente: true,
      },
      {
        insumoId: 11,
        nombre: 'Lúpulo Cascade',
        unidadMedida: 'g',
        requerido: 350,
        disponible: 500,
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
    id: 99,
    recetaId: 1,
    recetaNombre: 'Receta Amber Ale 200 L',
    cervezaId: 5,
    cervezaNombre: 'Murken Amber Ale',
    litrosProducidos: 200,
    stockCervezaResultante: 280,
    fecha: '2026-11-29T07:00:00Z',
    observacion: 'Cocción mañana',
    insumos: [
      {
        insumoId: 10,
        insumoNombre: 'Malta Pilsen',
        unidadMedida: 'kg',
        cantidadConsumida: 42.5,
      },
      {
        insumoId: 11,
        insumoNombre: 'Lúpulo Cascade',
        unidadMedida: 'g',
        cantidadConsumida: 350,
      },
    ],
    createdAt: '2026-11-29T07:00:00Z',
    ...overrides,
  }
}

describe('useProduccionStore', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.restoreAllMocks()
  })

  it('loads active recetas and previews availability when seleccionarReceta is called', async () => {
    const receta = makeRecetaActiva()
    const preview = makePrevisualizacion()
    const recetasSpy = vi.spyOn(produccionApi, 'listRecetasActivas').mockResolvedValue([receta])
    const previewSpy = vi.spyOn(produccionApi, 'previsualizarProduccion').mockResolvedValue(preview)

    const store = useProduccionStore()
    await store.fetchRecetasActivas()
    await store.seleccionarReceta(1)

    expect(recetasSpy).toHaveBeenCalledTimes(1)
    expect(store.recetasActivas).toEqual([receta])
    expect(store.recetaSeleccionadaId).toBe(1)
    expect(previewSpy).toHaveBeenCalledWith(1)
    expect(store.previsualizacion).toEqual(preview)
    expect(store.loadingPrevisualizacion).toBe(false)
    expect(store.error).toBeNull()

    await store.seleccionarReceta(null)
    expect(store.recetaSeleccionadaId).toBeNull()
    expect(store.previsualizacion).toBeNull()
  })

  it('prepares production (201), clears faltantes, refreshes preview/historial and refreshes alertas', async () => {
    const created = makeProduccion()
    const refreshedPreview = makePrevisualizacion({
      insumos: [
        {
          insumoId: 10,
          nombre: 'Malta Pilsen',
          unidadMedida: 'kg',
          requerido: 42.5,
          disponible: 57.5,
          faltante: 0,
          suficiente: true,
        },
      ],
    })

    const prepararSpy = vi.spyOn(produccionApi, 'prepararProduccion').mockResolvedValue(created)
    const previewSpy = vi
      .spyOn(produccionApi, 'previsualizarProduccion')
      .mockResolvedValue(refreshedPreview)
    const historialSpy = vi
      .spyOn(produccionApi, 'listProducciones')
      .mockResolvedValue([created])
    const alertasResumenSpy = vi
      .spyOn(alertasApi, 'fetchAlertasResumen')
      .mockResolvedValue({ totalActivas: 1 })

    const alertasStore = useAlertasStore()
    const refrescarSpy = vi.spyOn(alertasStore, 'refrescarResumen')

    const store = useProduccionStore()
    store.recetaSeleccionadaId = 1
    store.faltantes = [
      {
        insumoId: 10,
        nombre: 'Malta Pilsen',
        unidadMedida: 'kg',
        requerido: 42.5,
        disponible: 10,
        faltante: 32.5,
      },
    ]

    const result = await store.preparar(1, '  Cocción mañana  ')

    expect(prepararSpy).toHaveBeenCalledWith({
      recetaId: 1,
      observacion: 'Cocción mañana',
    })
    expect(result).toEqual(created)
    expect(store.ultimaProduccion).toEqual(created)
    expect(store.faltantes).toEqual([])
    expect(store.error).toBeNull()
    expect(previewSpy).toHaveBeenCalledWith(1)
    expect(store.previsualizacion).toEqual(refreshedPreview)
    expect(historialSpy).toHaveBeenCalledTimes(1)
    expect(store.historial).toEqual([created])
    expect(refrescarSpy).toHaveBeenCalledTimes(1)
    expect(alertasResumenSpy).toHaveBeenCalledTimes(1)
    expect(store.preparando).toBe(false)
  })

  it('captures faltantes[] on HTTP 409 Conflict without losing recetaSeleccionadaId', async () => {
    const faltantesMock: FaltanteInsumo[] = [
      {
        insumoId: 10,
        nombre: 'Malta Pilsen',
        unidadMedida: 'kg',
        requerido: 42.5,
        disponible: 20,
        faltante: 22.5,
      },
      {
        insumoId: 11,
        nombre: 'Lúpulo Cascade',
        unidadMedida: 'g',
        requerido: 350,
        disponible: 100,
        faltante: 250,
      },
    ]

    const conflictError = new ApiError('Insumos insuficientes', 409, {
      title: 'Insumos insuficientes',
      status: 409,
      detail: 'Faltan insumos para preparar la receta seleccionada.',
      faltantes: faltantesMock,
    } as ApiError['problem'])

    vi.spyOn(produccionApi, 'prepararProduccion').mockRejectedValue(conflictError)

    const store = useProduccionStore()
    store.recetaSeleccionadaId = 1

    const result = await store.preparar(1, null)

    expect(result).toBeNull()
    expect(store.recetaSeleccionadaId).toBe(1)
    expect(store.ultimaProduccion).toBeNull()
    expect(store.error).toBe('Faltan insumos para preparar la receta seleccionada.')
    expect(store.faltantes).toEqual(faltantesMock)
    expect(store.preparando).toBe(false)

    store.clearFeedback()
    expect(store.error).toBeNull()
    expect(store.faltantes).toEqual([])
  })

  it('applies sanitized historial filters and resets filters', async () => {
    const prod = makeProduccion()
    const listSpy = vi.spyOn(produccionApi, 'listProducciones').mockResolvedValue([prod])

    const store = useProduccionStore()
    await store.fetchHistorial({
      recetaId: 1,
      cervezaId: 5,
      desde: ' 2026-11-01 ',
      hasta: '2026-11-30',
    })

    expect(listSpy).toHaveBeenCalledWith({
      recetaId: 1,
      cervezaId: 5,
      desde: '2026-11-01',
      hasta: '2026-11-30',
    })
    expect(store.historial).toEqual([prod])
    expect(store.loading).toBe(false)

    await store.resetFilters()
    expect(store.filters).toEqual({})
    expect(listSpy).toHaveBeenLastCalledWith({})
  })
})
