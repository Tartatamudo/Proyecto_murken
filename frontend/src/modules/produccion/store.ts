import { defineStore } from 'pinia'
import { ref } from 'vue'
import { ApiError } from '@/api/client'
import { useAlertasStore } from '@/modules/alertas/store'
import * as produccionApi from './api'
import type {
  FaltanteInsumo,
  PrepararProduccionPayload,
  PrevisualizacionProduccion,
  Produccion,
  ProduccionesFilter,
  RecetaActivaOption,
} from './types'

function sanitizeFilters(raw: ProduccionesFilter): ProduccionesFilter {
  const clean: ProduccionesFilter = {}

  if (raw.recetaId !== undefined && raw.recetaId !== null && Number.isFinite(raw.recetaId)) {
    clean.recetaId = raw.recetaId
  }

  if (raw.cervezaId !== undefined && raw.cervezaId !== null && Number.isFinite(raw.cervezaId)) {
    clean.cervezaId = raw.cervezaId
  }

  const desde = raw.desde?.trim()
  if (desde) {
    clean.desde = desde
  }

  const hasta = raw.hasta?.trim()
  if (hasta) {
    clean.hasta = hasta
  }

  return clean
}

function extractErrorMessage(err: unknown, fallbackMessage: string): string {
  if (err instanceof ApiError) {
    return err.problem?.detail || err.problem?.title || err.message
  }
  if (err instanceof Error) {
    return err.message
  }
  return fallbackMessage
}

export const useProduccionStore = defineStore('produccion', () => {
  const recetasActivas = ref<RecetaActivaOption[]>([])
  const recetaSeleccionadaId = ref<number | null>(null)
  const previsualizacion = ref<PrevisualizacionProduccion | null>(null)
  const historial = ref<Produccion[]>([])
  const faltantes = ref<FaltanteInsumo[]>([])
  const ultimaProduccion = ref<Produccion | null>(null)
  const loading = ref(false)
  const loadingPrevisualizacion = ref(false)
  const preparando = ref(false)
  const error = ref<string | null>(null)
  const filters = ref<ProduccionesFilter>({})

  function clearFeedback(): void {
    error.value = null
    faltantes.value = []
    ultimaProduccion.value = null
  }

  async function fetchRecetasActivas(): Promise<void> {
    try {
      recetasActivas.value = await produccionApi.listRecetasActivas()
    } catch (err) {
      error.value = extractErrorMessage(err, 'No fue posible cargar las recetas activas')
    }
  }

  async function previsualizar(recetaId: number): Promise<PrevisualizacionProduccion | null> {
    loadingPrevisualizacion.value = true
    try {
      const result = await produccionApi.previsualizarProduccion(recetaId)
      previsualizacion.value = result
      return result
    } catch (err) {
      previsualizacion.value = null
      error.value = extractErrorMessage(err, 'No fue posible previsualizar la producción')
      return null
    } finally {
      loadingPrevisualizacion.value = false
    }
  }

  async function seleccionarReceta(recetaId: number | null): Promise<void> {
    clearFeedback()

    if (recetaId === null || !Number.isFinite(recetaId) || recetaId <= 0) {
      recetaSeleccionadaId.value = null
      previsualizacion.value = null
      return
    }

    recetaSeleccionadaId.value = recetaId
    await previsualizar(recetaId)
  }

  async function fetchHistorial(nextFilters?: ProduccionesFilter): Promise<void> {
    if (nextFilters !== undefined) {
      filters.value = sanitizeFilters(nextFilters)
    }

    loading.value = true
    try {
      historial.value = await produccionApi.listProducciones(sanitizeFilters(filters.value))
    } catch (err) {
      error.value = extractErrorMessage(err, 'No fue posible cargar el historial de producciones')
    } finally {
      loading.value = false
    }
  }

  async function preparar(recetaId: number, observacion?: string | null): Promise<Produccion | null> {
    preparando.value = true
    error.value = null
    faltantes.value = []
    ultimaProduccion.value = null

    const trimmedObs = observacion?.trim()
    const payload: PrepararProduccionPayload = {
      recetaId,
      observacion: trimmedObs ? trimmedObs : null,
    }

    try {
      const created = await produccionApi.prepararProduccion(payload)
      ultimaProduccion.value = created
      faltantes.value = []
      void useAlertasStore().refrescarResumen()
      await Promise.all([previsualizar(recetaId), fetchHistorial()])
      return created
    } catch (err) {
      error.value = extractErrorMessage(err, 'No fue posible preparar la cerveza')
      if (err instanceof ApiError && err.status === 409) {
        const problemFaltantes = (err.problem as { faltantes?: FaltanteInsumo[] } | undefined)?.faltantes
        faltantes.value = Array.isArray(problemFaltantes) ? problemFaltantes : []
      }
      return null
    } finally {
      preparando.value = false
    }
  }

  async function resetFilters(): Promise<void> {
    filters.value = {}
    await fetchHistorial()
  }

  return {
    recetasActivas,
    recetaSeleccionadaId,
    previsualizacion,
    historial,
    faltantes,
    ultimaProduccion,
    loading,
    loadingPrevisualizacion,
    preparando,
    error,
    filters,
    clearFeedback,
    fetchRecetasActivas,
    seleccionarReceta,
    previsualizar,
    preparar,
    fetchHistorial,
    resetFilters,
  }
})
