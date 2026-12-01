import { defineStore } from 'pinia'
import { ref } from 'vue'
import { ApiError } from '@/api/client'
import * as ventasApi from './api'
import {
  ESTADOS_VENTA,
  TIPOS_VENTA,
  type AnularVentaPayload,
  type BarrilStockOption,
  type CervezaVentaOption,
  type Venta,
  type VentaPayload,
  type VentasFilter,
} from './types'

function sanitizeFilters(raw: VentasFilter): VentasFilter {
  const clean: VentasFilter = {}

  if (raw.cervezaId !== undefined && raw.cervezaId !== null && Number.isFinite(raw.cervezaId)) {
    clean.cervezaId = raw.cervezaId
  }

  if (raw.tipoVenta && TIPOS_VENTA.includes(raw.tipoVenta)) {
    clean.tipoVenta = raw.tipoVenta
  }

  if (raw.estado && ESTADOS_VENTA.includes(raw.estado)) {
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

export const useVentasStore = defineStore('ventas', () => {
  const items = ref<Venta[]>([])
  const cervezasActivas = ref<CervezaVentaOption[]>([])
  const barrilesStock = ref<BarrilStockOption[]>([])
  const loading = ref(false)
  const saving = ref(false)
  const error = ref<string | null>(null)
  const fieldErrors = ref<Record<string, string>>({})
  const filters = ref<VentasFilter>({})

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

  async function fetchCatalogos(): Promise<void> {
    try {
      const [cervezas, barriles] = await Promise.all([
        ventasApi.listCervezasActivas(),
        ventasApi.listBarrilesStock(),
      ])
      cervezasActivas.value = cervezas
      barrilesStock.value = barriles
    } catch (err) {
      applyError(err, 'No fue posible cargar los catálogos de cervezas y barriles')
    }
  }

  async function fetchVentas(nextFilters?: VentasFilter): Promise<void> {
    if (nextFilters !== undefined) {
      filters.value = sanitizeFilters(nextFilters)
    }

    loading.value = true
    error.value = null
    try {
      items.value = await ventasApi.listVentas(sanitizeFilters(filters.value))
    } catch (err) {
      applyError(err, 'No fue posible cargar el historial de ventas')
    } finally {
      loading.value = false
    }
  }

  async function registrarVenta(payload: VentaPayload): Promise<Venta | null> {
    saving.value = true
    clearErrors()
    try {
      const created = await ventasApi.createVenta(payload)
      await Promise.all([fetchVentas(), fetchCatalogos()])
      return created
    } catch (err) {
      applyError(err, 'No fue posible registrar la venta')
      return null
    } finally {
      saving.value = false
    }
  }

  async function anularVenta(id: number, payload: AnularVentaPayload): Promise<Venta | null> {
    saving.value = true
    clearErrors()
    try {
      const updated = await ventasApi.anularVenta(id, payload)
      await Promise.all([fetchVentas(), fetchCatalogos()])
      return updated
    } catch (err) {
      applyError(err, 'No fue posible anular la venta')
      return null
    } finally {
      saving.value = false
    }
  }

  async function resetFilters(): Promise<void> {
    filters.value = {}
    await fetchVentas()
  }

  return {
    items,
    cervezasActivas,
    barrilesStock,
    loading,
    saving,
    error,
    fieldErrors,
    filters,
    clearErrors,
    fetchCatalogos,
    fetchVentas,
    registrarVenta,
    anularVenta,
    resetFilters,
  }
})
