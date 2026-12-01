import { defineStore } from 'pinia'
import { ref } from 'vue'
import { ApiError } from '@/api/client'
import * as barrilesApi from './api'
import {
  CAPACIDADES_BARRIL,
  type AnularEmbarriladoPayload,
  type BarrilStock,
  type BarrilStockFilter,
  type CervezaGranelOption,
  type Embarrilado,
  type EmbarriladosFilter,
  type EmbarrilarPayload,
} from './types'

function sanitizeStockFilters(raw: BarrilStockFilter): BarrilStockFilter {
  const clean: BarrilStockFilter = {}

  if (raw.cervezaId !== undefined && raw.cervezaId !== null && Number.isFinite(raw.cervezaId)) {
    clean.cervezaId = raw.cervezaId
  }

  if (
    raw.capacidadLitros !== undefined &&
    raw.capacidadLitros !== null &&
    CAPACIDADES_BARRIL.includes(raw.capacidadLitros)
  ) {
    clean.capacidadLitros = raw.capacidadLitros
  }

  return clean
}

function sanitizeEmbarriladosFilters(raw: EmbarriladosFilter): EmbarriladosFilter {
  const clean: EmbarriladosFilter = {}

  if (raw.cervezaId !== undefined && raw.cervezaId !== null && Number.isFinite(raw.cervezaId)) {
    clean.cervezaId = raw.cervezaId
  }

  if (raw.estado) {
    clean.estado = raw.estado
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

export const useBarrilesStore = defineStore('barriles', () => {
  const stock = ref<BarrilStock[]>([])
  const embarrilados = ref<Embarrilado[]>([])
  const cervezasActivas = ref<CervezaGranelOption[]>([])
  const loading = ref(false)
  const saving = ref(false)
  const error = ref<string | null>(null)
  const fieldErrors = ref<Record<string, string>>({})
  const stockFilters = ref<BarrilStockFilter>({})
  const embarriladosFilters = ref<EmbarriladosFilter>({})

  let pendingLoads = 0

  function startLoading(): void {
    pendingLoads += 1
    loading.value = true
  }

  function stopLoading(): void {
    pendingLoads = Math.max(0, pendingLoads - 1)
    loading.value = pendingLoads > 0
  }

  function clearErrors(): void {
    error.value = null
    fieldErrors.value = {}
  }

  function applyError(err: unknown, fallbackMessage: string): void {
    if (err instanceof ApiError) {
      error.value = err.problem?.detail || err.problem?.title || err.message
      fieldErrors.value = err.problem?.errors ? { ...err.problem.errors } : {}
      return
    }

    if (err instanceof Error) {
      error.value = err.message
      fieldErrors.value = {}
      return
    }

    error.value = fallbackMessage
    fieldErrors.value = {}
  }

  async function fetchCervezasActivas(): Promise<void> {
    try {
      cervezasActivas.value = await barrilesApi.listCervezasActivas()
    } catch (err) {
      applyError(err, 'No fue posible cargar las cervezas activas')
    }
  }

  async function fetchStock(nextFilters?: BarrilStockFilter): Promise<void> {
    if (nextFilters !== undefined) {
      stockFilters.value = sanitizeStockFilters(nextFilters)
    }

    startLoading()
    error.value = null
    try {
      stock.value = await barrilesApi.listBarrilesStock(sanitizeStockFilters(stockFilters.value))
    } catch (err) {
      applyError(err, 'No fue posible cargar el stock de barriles llenos')
    } finally {
      stopLoading()
    }
  }

  async function fetchEmbarrilados(nextFilters?: EmbarriladosFilter): Promise<void> {
    if (nextFilters !== undefined) {
      embarriladosFilters.value = sanitizeEmbarriladosFilters(nextFilters)
    }

    startLoading()
    error.value = null
    try {
      embarrilados.value = await barrilesApi.listEmbarrilados(
        sanitizeEmbarriladosFilters(embarriladosFilters.value),
      )
    } catch (err) {
      applyError(err, 'No fue posible cargar el historial de embarrilados')
    } finally {
      stopLoading()
    }
  }

  async function embarrilar(payload: EmbarrilarPayload): Promise<Embarrilado | null> {
    saving.value = true
    clearErrors()
    try {
      const created = await barrilesApi.embarrilar(payload)
      await Promise.all([fetchStock(), fetchEmbarrilados(), fetchCervezasActivas()])
      return created
    } catch (err) {
      applyError(err, 'No fue posible registrar el embarrilado')
      return null
    } finally {
      saving.value = false
    }
  }

  async function anularEmbarrilado(
    id: number,
    payload: AnularEmbarriladoPayload,
  ): Promise<Embarrilado | null> {
    saving.value = true
    clearErrors()
    try {
      const updated = await barrilesApi.anularEmbarrilado(id, payload)
      await Promise.all([fetchStock(), fetchEmbarrilados(), fetchCervezasActivas()])
      return updated
    } catch (err) {
      applyError(err, 'No fue posible anular el embarrilado')
      return null
    } finally {
      saving.value = false
    }
  }

  async function resetEmbarriladosFilters(): Promise<void> {
    embarriladosFilters.value = {}
    await fetchEmbarrilados()
  }

  return {
    stock,
    embarrilados,
    cervezasActivas,
    loading,
    saving,
    error,
    fieldErrors,
    stockFilters,
    embarriladosFilters,
    clearErrors,
    fetchCervezasActivas,
    fetchStock,
    fetchEmbarrilados,
    embarrilar,
    anularEmbarrilado,
    resetEmbarriladosFilters,
  }
})
