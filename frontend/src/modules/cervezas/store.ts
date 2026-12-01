import { defineStore } from 'pinia'
import { ref } from 'vue'
import { ApiError } from '@/api/client'
import * as cervezasApi from './api'
import type { Cerveza, CervezaPayload, CervezasFilter } from './types'

export type ActivoFilter = 'todos' | 'activos' | 'inactivos'

export const useCervezasStore = defineStore('cervezas', () => {
  const items = ref<Cerveza[]>([])
  const loading = ref(false)
  const saving = ref(false)
  const error = ref<string | null>(null)
  const fieldErrors = ref<Record<string, string>>({})
  const searchQuery = ref('')
  const activoFilter = ref<ActivoFilter>('todos')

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

  function buildFilter(): CervezasFilter {
    const filter: CervezasFilter = {}
    if (activoFilter.value === 'activos') {
      filter.activo = true
    } else if (activoFilter.value === 'inactivos') {
      filter.activo = false
    }

    const q = searchQuery.value.trim()
    if (q) {
      filter.q = q
    }

    return filter
  }

  function matchesCurrentFilter(cerveza: Cerveza): boolean {
    if (activoFilter.value === 'activos' && !cerveza.activo) {
      return false
    }
    if (activoFilter.value === 'inactivos' && cerveza.activo) {
      return false
    }
    const q = searchQuery.value.trim().toLowerCase()
    if (q && !cerveza.nombre.toLowerCase().includes(q)) {
      return false
    }
    return true
  }

  async function fetchCervezas(): Promise<void> {
    loading.value = true
    error.value = null
    try {
      items.value = await cervezasApi.listCervezas(buildFilter())
    } catch (err) {
      applyError(err, 'No fue posible cargar las cervezas')
    } finally {
      loading.value = false
    }
  }

  async function createCerveza(payload: CervezaPayload): Promise<Cerveza | null> {
    saving.value = true
    clearErrors()
    try {
      const created = await cervezasApi.createCerveza(payload)
      if (matchesCurrentFilter(created)) {
        items.value = [...items.value, created]
      }
      return created
    } catch (err) {
      applyError(err, 'No fue posible crear la cerveza')
      return null
    } finally {
      saving.value = false
    }
  }

  async function updateCerveza(id: number, payload: CervezaPayload): Promise<Cerveza | null> {
    saving.value = true
    clearErrors()
    try {
      const updated = await cervezasApi.updateCerveza(id, payload)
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
      applyError(err, 'No fue posible actualizar la cerveza')
      return null
    } finally {
      saving.value = false
    }
  }

  async function toggleEstado(id: number, activo?: boolean): Promise<Cerveza | null> {
    const current = items.value.find((item) => item.id === id)
    const nextActivo = activo ?? (current ? !current.activo : undefined)
    if (nextActivo === undefined) {
      error.value = 'Cerveza no encontrada para cambiar estado'
      return null
    }

    saving.value = true
    clearErrors()
    try {
      const updated = await cervezasApi.updateCervezaEstado(id, nextActivo)
      if (matchesCurrentFilter(updated)) {
        items.value = items.value.map((item) => (item.id === id ? updated : item))
      } else {
        items.value = items.value.filter((item) => item.id !== id)
      }
      return updated
    } catch (err) {
      applyError(err, 'No fue posible actualizar el estado de la cerveza')
      return null
    } finally {
      saving.value = false
    }
  }

  return {
    items,
    loading,
    saving,
    error,
    fieldErrors,
    searchQuery,
    activoFilter,
    clearErrors,
    fetchCervezas,
    createCerveza,
    updateCerveza,
    toggleEstado,
  }
})
