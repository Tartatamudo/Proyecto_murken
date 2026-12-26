import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { isAbortError } from '@/api/client'
import { extractErrorMessage } from '@/utils/errors'
import { getLitrosEquivalentes } from '@/utils/numbers'
import * as stockApi from './api'
import {
  CAPACIDADES_BARRIL,
  type StockBarrilItem,
  type StockCervezaItem,
  type StockFilter,
  type StockInsumoItem,
} from './types'

function createDefaultFilters(): StockFilter {
  return {
    soloEnAlerta: false,
    soloActivos: false,
    capacidadLitros: null,
    q: '',
  }
}

function normalizeFilters(raw: StockFilter): StockFilter {
  const normalized: StockFilter = {
    soloEnAlerta: Boolean(raw.soloEnAlerta),
    soloActivos: Boolean(raw.soloActivos),
    capacidadLitros:
      raw.capacidadLitros !== undefined &&
      raw.capacidadLitros !== null &&
      CAPACIDADES_BARRIL.includes(raw.capacidadLitros)
        ? raw.capacidadLitros
        : null,
    q: raw.q ?? '',
  }

  if (raw.cervezaId !== undefined && raw.cervezaId !== null && Number.isFinite(raw.cervezaId)) {
    normalized.cervezaId = raw.cervezaId
  }

  return normalized
}

export const useStockStore = defineStore('stock', () => {
  const insumos = ref<StockInsumoItem[]>([])
  const cervezas = ref<StockCervezaItem[]>([])
  const barriles = ref<StockBarrilItem[]>([])
  const loading = ref(false)
  const error = ref<string | null>(null)
  const filters = ref<StockFilter>(createDefaultFilters())

  let pendingLoads = 0
  let globalController: AbortController | null = null

  const totalInsumosEnAlerta = computed(
    () => insumos.value.filter((item) => item.enAlerta).length,
  )

  const totalLitrosGranel = computed(() =>
    cervezas.value.reduce((acc, item) => acc + Number(item.stockLitros || 0), 0),
  )

  const totalBarrilesLlenos = computed(() =>
    barriles.value.reduce((acc, item) => acc + Number(item.cantidadLlenos || 0), 0),
  )

  const totalLitrosEnBarriles = computed(() =>
    barriles.value.reduce((acc, item) => acc + getLitrosEquivalentes(item), 0),
  )

  function startLoading(): void {
    pendingLoads += 1
    loading.value = true
  }

  function stopLoading(): void {
    pendingLoads = Math.max(0, pendingLoads - 1)
    loading.value = pendingLoads > 0
  }

  function applyError(err: unknown, fallbackMessage: string): void {
    error.value = extractErrorMessage(err, fallbackMessage)
  }

  function mergeFilters(nextFilters?: Partial<StockFilter>): void {
    if (nextFilters !== undefined) {
      filters.value = normalizeFilters({ ...filters.value, ...nextFilters })
    }
  }

  async function fetchStockGlobal(nextFilters?: Partial<StockFilter>): Promise<void> {
    mergeFilters(nextFilters)
    globalController?.abort()
    const controller = new AbortController()
    globalController = controller
    startLoading()
    error.value = null
    try {
      const data = await stockApi.getStockGlobal(filters.value, controller.signal)
      if (controller !== globalController) return
      insumos.value = data.insumos
      cervezas.value = data.cervezas
      barriles.value = data.barriles
    } catch (err) {
      if (isAbortError(err)) return
      applyError(err, 'No fue posible consultar el stock global')
    } finally {
      if (controller === globalController) {
        globalController = null
      }
      stopLoading()
    }
  }

  async function fetchInsumos(nextFilters?: Partial<StockFilter>): Promise<void> {
    mergeFilters(nextFilters)
    startLoading()
    error.value = null
    try {
      insumos.value = await stockApi.getStockInsumos(filters.value)
    } catch (err) {
      applyError(err, 'No fue posible consultar el stock de insumos')
    } finally {
      stopLoading()
    }
  }

  async function fetchCervezas(nextFilters?: Partial<StockFilter>): Promise<void> {
    mergeFilters(nextFilters)
    startLoading()
    error.value = null
    try {
      cervezas.value = await stockApi.getStockCervezas(filters.value)
    } catch (err) {
      applyError(err, 'No fue posible consultar el stock de cervezas a granel')
    } finally {
      stopLoading()
    }
  }

  async function fetchBarriles(nextFilters?: Partial<StockFilter>): Promise<void> {
    mergeFilters(nextFilters)
    startLoading()
    error.value = null
    try {
      barriles.value = await stockApi.getStockBarriles(filters.value)
    } catch (err) {
      applyError(err, 'No fue posible consultar el stock de barriles llenos')
    } finally {
      stopLoading()
    }
  }

  async function setFilters(nextFilters: Partial<StockFilter>): Promise<void> {
    await fetchStockGlobal(nextFilters)
  }

  async function resetFilters(): Promise<void> {
    filters.value = createDefaultFilters()
    await fetchStockGlobal()
  }

  return {
    insumos,
    cervezas,
    barriles,
    loading,
    error,
    filters,
    totalInsumosEnAlerta,
    totalLitrosGranel,
    totalBarrilesLlenos,
    totalLitrosEnBarriles,
    fetchStockGlobal,
    fetchInsumos,
    fetchCervezas,
    fetchBarriles,
    setFilters,
    resetFilters,
  }
})
