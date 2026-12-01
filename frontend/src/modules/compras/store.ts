import { defineStore } from 'pinia'
import { ref } from 'vue'
import { ApiError } from '@/api/client'
import { useAlertasStore } from '@/modules/alertas/store'
import * as comprasApi from './api'
import type {
  AnularCompraPayload,
  Compra,
  CompraPayload,
  ComprasFilter,
  InsumoActivoOption,
} from './types'

function sanitizeFilters(raw: ComprasFilter): ComprasFilter {
  const clean: ComprasFilter = {}

  if (raw.insumoId !== undefined && raw.insumoId !== null && Number.isFinite(raw.insumoId)) {
    clean.insumoId = raw.insumoId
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

export const useComprasStore = defineStore('compras', () => {
  const items = ref<Compra[]>([])
  const insumosActivos = ref<InsumoActivoOption[]>([])
  const loading = ref(false)
  const saving = ref(false)
  const error = ref<string | null>(null)
  const fieldErrors = ref<Record<string, string>>({})
  const filters = ref<ComprasFilter>({})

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

  function matchesCurrentFilter(compra: Compra): boolean {
    const clean = sanitizeFilters(filters.value)

    if (clean.insumoId !== undefined && compra.insumoId !== clean.insumoId) {
      return false
    }

    if (clean.estado && compra.estado !== clean.estado) {
      return false
    }

    const fechaDia = compra.fecha.slice(0, 10)
    if (clean.desde && fechaDia < clean.desde) {
      return false
    }

    if (clean.hasta && fechaDia > clean.hasta) {
      return false
    }

    return true
  }

  function updateInsumoStockLocal(insumoId: number, stockResultante: number): void {
    insumosActivos.value = insumosActivos.value.map((insumo) =>
      insumo.id === insumoId ? { ...insumo, stockActual: stockResultante } : insumo,
    )
  }

  async function fetchInsumosActivos(): Promise<void> {
    try {
      insumosActivos.value = await comprasApi.listInsumosActivos()
    } catch (err) {
      applyError(err, 'No fue posible cargar los insumos activos')
    }
  }

  async function fetchCompras(nextFilters?: ComprasFilter): Promise<void> {
    if (nextFilters !== undefined) {
      filters.value = sanitizeFilters(nextFilters)
    }

    loading.value = true
    error.value = null
    try {
      items.value = await comprasApi.listCompras(sanitizeFilters(filters.value))
    } catch (err) {
      applyError(err, 'No fue posible cargar el historial de compras')
    } finally {
      loading.value = false
    }
  }

  async function registrarCompra(payload: CompraPayload): Promise<Compra | null> {
    saving.value = true
    clearErrors()
    try {
      const created = await comprasApi.createCompra(payload)
      if (matchesCurrentFilter(created)) {
        items.value = [created, ...items.value]
      }
      updateInsumoStockLocal(created.insumoId, created.stockResultante)
      void useAlertasStore().refrescarResumen()
      return created
    } catch (err) {
      applyError(err, 'No fue posible registrar la compra')
      return null
    } finally {
      saving.value = false
    }
  }

  async function anularCompra(id: number, payload: AnularCompraPayload): Promise<Compra | null> {
    saving.value = true
    clearErrors()
    try {
      const updated = await comprasApi.anularCompra(id, payload)
      if (matchesCurrentFilter(updated)) {
        const exists = items.value.some((item) => item.id === id)
        items.value = exists
          ? items.value.map((item) => (item.id === id ? updated : item))
          : [updated, ...items.value]
      } else {
        items.value = items.value.filter((item) => item.id !== id)
      }
      updateInsumoStockLocal(updated.insumoId, updated.stockResultante)
      void useAlertasStore().refrescarResumen()
      return updated
    } catch (err) {
      applyError(err, 'No fue posible anular la compra')
      return null
    } finally {
      saving.value = false
    }
  }

  async function resetFilters(): Promise<void> {
    filters.value = {}
    await fetchCompras()
  }

  return {
    items,
    insumosActivos,
    loading,
    saving,
    error,
    fieldErrors,
    filters,
    clearErrors,
    fetchInsumosActivos,
    fetchCompras,
    registrarCompra,
    anularCompra,
    resetFilters,
  }
})
