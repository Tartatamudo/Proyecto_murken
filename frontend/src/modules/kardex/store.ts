import { defineStore } from 'pinia'
import { ref } from 'vue'
import { isAbortError } from '@/api/client'
import { extractErrorMessage } from '@/utils/errors'
import * as kardexApi from './api'
import type { KardexFilter, KardexMovimiento } from './types'

const DEFAULT_PAGE_SIZE = 25

function sanitizeFilters(raw: KardexFilter): KardexFilter {
  const clean: KardexFilter = {}

  if (raw.itemTipo) {
    clean.itemTipo = raw.itemTipo
  }

  if (raw.insumoId !== undefined && raw.insumoId !== null && Number.isFinite(raw.insumoId)) {
    clean.insumoId = raw.insumoId
  }

  if (raw.cervezaId !== undefined && raw.cervezaId !== null && Number.isFinite(raw.cervezaId)) {
    clean.cervezaId = raw.cervezaId
  }

  if (
    raw.capacidadBarrilLitros !== undefined &&
    raw.capacidadBarrilLitros !== null &&
    Number.isFinite(raw.capacidadBarrilLitros)
  ) {
    clean.capacidadBarrilLitros = raw.capacidadBarrilLitros
  }

  if (raw.tipoMovimiento) {
    clean.tipoMovimiento = raw.tipoMovimiento
  }

  if (raw.origenTipo) {
    clean.origenTipo = raw.origenTipo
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

export const useKardexStore = defineStore('kardex', () => {
  const items = ref<KardexMovimiento[]>([])
  const page = ref(0)
  const size = ref(DEFAULT_PAGE_SIZE)
  const totalElements = ref(0)
  const totalPages = ref(0)
  const first = ref(true)
  const last = ref(true)
  const loading = ref(false)
  const error = ref<string | null>(null)
  const filters = ref<KardexFilter>({})

  let currentController: AbortController | null = null

  function applyError(err: unknown, fallbackMessage: string): void {
    error.value = extractErrorMessage(err, fallbackMessage)
  }

  async function fetchMovimientos(targetPage = page.value): Promise<void> {
    currentController?.abort()
    const controller = new AbortController()
    currentController = controller
    loading.value = true
    error.value = null
    try {
      const response = await kardexApi.fetchKardexPage(
        filters.value,
        targetPage,
        size.value,
        controller.signal,
      )
      if (controller !== currentController) return
      items.value = response.content
      page.value = response.page
      size.value = response.size
      totalElements.value = response.totalElements
      totalPages.value = response.totalPages
      first.value = response.first
      last.value = response.last
    } catch (err) {
      if (isAbortError(err)) return
      applyError(err, 'No fue posible cargar los movimientos del Kardex')
    } finally {
      if (controller === currentController) {
        currentController = null
        loading.value = false
      }
    }
  }

  async function applyFilters(nextFilters: KardexFilter): Promise<void> {
    filters.value = sanitizeFilters(nextFilters)
    page.value = 0
    size.value = DEFAULT_PAGE_SIZE
    await fetchMovimientos(0)
  }

  async function resetFilters(): Promise<void> {
    filters.value = {}
    page.value = 0
    size.value = DEFAULT_PAGE_SIZE
    await fetchMovimientos(0)
  }

  async function goToPage(targetPage: number): Promise<void> {
    if (targetPage < 0) {
      return
    }
    if (totalPages.value > 0 && targetPage >= totalPages.value) {
      return
    }
    await fetchMovimientos(targetPage)
  }

  async function nextPage(): Promise<void> {
    if (last.value) {
      return
    }
    if (totalPages.value > 0 && page.value + 1 >= totalPages.value) {
      return
    }
    await goToPage(page.value + 1)
  }

  async function prevPage(): Promise<void> {
    if (first.value || page.value <= 0) {
      return
    }
    await goToPage(page.value - 1)
  }

  return {
    items,
    page,
    size,
    totalElements,
    totalPages,
    first,
    last,
    loading,
    error,
    filters,
    fetchMovimientos,
    applyFilters,
    resetFilters,
    goToPage,
    nextPage,
    prevPage,
  }
})
