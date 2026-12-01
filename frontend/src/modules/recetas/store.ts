import { defineStore } from 'pinia'
import { ref } from 'vue'
import { ApiError } from '@/api/client'
import * as recetasApi from './api'
import type {
  CervezaOption,
  InsumoOption,
  Receta,
  RecetaPayload,
  RecetasFilter,
} from './types'

export type ActivaFilter = 'todas' | 'activas' | 'inactivas'

export const useRecetasStore = defineStore('recetas', () => {
  const items = ref<Receta[]>([])
  const cervezasActivas = ref<CervezaOption[]>([])
  const insumosActivos = ref<InsumoOption[]>([])
  const loading = ref(false)
  const saving = ref(false)
  const error = ref<string | null>(null)
  const fieldErrors = ref<Record<string, string>>({})
  const searchQuery = ref('')
  const activaFilter = ref<ActivaFilter>('todas')
  const cervezaFilter = ref<number | null>(null)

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

  function buildFilter(): RecetasFilter {
    const filter: RecetasFilter = {}

    if (activaFilter.value === 'activas') {
      filter.activa = true
    } else if (activaFilter.value === 'inactivas') {
      filter.activa = false
    }

    if (cervezaFilter.value !== null && Number.isFinite(cervezaFilter.value)) {
      filter.cervezaId = cervezaFilter.value
    }

    const q = searchQuery.value.trim()
    if (q) {
      filter.q = q
    }

    return filter
  }

  function matchesCurrentFilter(receta: Receta): boolean {
    if (activaFilter.value === 'activas' && !receta.activa) {
      return false
    }
    if (activaFilter.value === 'inactivas' && receta.activa) {
      return false
    }
    if (cervezaFilter.value !== null && receta.cervezaId !== cervezaFilter.value) {
      return false
    }
    const q = searchQuery.value.trim().toLowerCase()
    if (q && !receta.nombre.toLowerCase().includes(q)) {
      return false
    }
    return true
  }

  async function fetchCatalogos(): Promise<void> {
    try {
      const [cervezas, insumos] = await Promise.all([
        recetasApi.listCervezasActivas(),
        recetasApi.listInsumosActivos(),
      ])
      cervezasActivas.value = cervezas
      insumosActivos.value = insumos
    } catch (err) {
      applyError(err, 'No fue posible cargar los catálogos de cervezas e insumos')
    }
  }

  async function fetchRecetas(): Promise<void> {
    loading.value = true
    error.value = null
    try {
      items.value = await recetasApi.listRecetas(buildFilter())
    } catch (err) {
      applyError(err, 'No fue posible cargar las recetas')
    } finally {
      loading.value = false
    }
  }

  async function createReceta(payload: RecetaPayload): Promise<Receta | null> {
    saving.value = true
    clearErrors()
    try {
      const created = await recetasApi.createReceta(payload)
      if (matchesCurrentFilter(created)) {
        items.value = [...items.value, created]
      }
      return created
    } catch (err) {
      applyError(err, 'No fue posible crear la receta')
      return null
    } finally {
      saving.value = false
    }
  }

  async function updateReceta(id: number, payload: RecetaPayload): Promise<Receta | null> {
    saving.value = true
    clearErrors()
    try {
      const updated = await recetasApi.updateReceta(id, payload)
      if (matchesCurrentFilter(updated)) {
        const exists = items.value.some((item) => item.id === id)
        items.value = exists
          ? items.value.map((item) => (item.id === id ? updated : item))
          : [...items.value, updated]
      } else {
        items.value = items.value.filter((item) => item.id !== id)
      }
      return updated
    } catch (err) {
      applyError(err, 'No fue posible actualizar la receta')
      return null
    } finally {
      saving.value = false
    }
  }

  async function toggleEstado(id: number, activa?: boolean): Promise<Receta | null> {
    const current = items.value.find((item) => item.id === id)
    const nextActiva = activa ?? (current ? !current.activa : undefined)
    if (nextActiva === undefined) {
      error.value = 'Receta no encontrada para cambiar estado'
      return null
    }

    saving.value = true
    clearErrors()
    try {
      const updated = await recetasApi.updateRecetaEstado(id, nextActiva)
      if (matchesCurrentFilter(updated)) {
        items.value = items.value.map((item) => (item.id === id ? updated : item))
      } else {
        items.value = items.value.filter((item) => item.id !== id)
      }
      return updated
    } catch (err) {
      applyError(err, 'No fue posible actualizar el estado de la receta')
      return null
    } finally {
      saving.value = false
    }
  }

  return {
    items,
    cervezasActivas,
    insumosActivos,
    loading,
    saving,
    error,
    fieldErrors,
    searchQuery,
    activaFilter,
    cervezaFilter,
    clearErrors,
    fetchCatalogos,
    fetchRecetas,
    createReceta,
    updateReceta,
    toggleEstado,
  }
})
