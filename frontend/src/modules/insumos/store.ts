import { defineStore } from 'pinia'
import { ref } from 'vue'
import { ApiError } from '@/api/client'
import { useAlertasStore } from '@/modules/alertas/store'
import * as insumosApi from './api'
import type { Insumo, InsumoPayload, InsumosFilter } from './types'

export type ActivoFilter = 'todos' | 'activos' | 'inactivos'

export const useInsumosStore = defineStore('insumos', () => {
  const items = ref<Insumo[]>([])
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

  function buildFilter(): InsumosFilter {
    const filter: InsumosFilter = {}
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

  function matchesCurrentFilter(insumo: Insumo): boolean {
    if (activoFilter.value === 'activos' && !insumo.activo) {
      return false
    }
    if (activoFilter.value === 'inactivos' && insumo.activo) {
      return false
    }
    const q = searchQuery.value.trim().toLowerCase()
    if (q && !insumo.nombre.toLowerCase().includes(q)) {
      return false
    }
    return true
  }

  async function fetchInsumos(): Promise<void> {
    loading.value = true
    error.value = null
    try {
      items.value = await insumosApi.listInsumos(buildFilter())
    } catch (err) {
      applyError(err, 'No fue posible cargar los insumos')
    } finally {
      loading.value = false
    }
  }

  async function createInsumo(payload: InsumoPayload): Promise<Insumo | null> {
    saving.value = true
    clearErrors()
    try {
      const created = await insumosApi.createInsumo(payload)
      if (matchesCurrentFilter(created)) {
        items.value = [...items.value, created]
      }
      void useAlertasStore().refrescarResumen()
      return created
    } catch (err) {
      applyError(err, 'No fue posible crear el insumo')
      return null
    } finally {
      saving.value = false
    }
  }

  async function updateInsumo(id: number, payload: InsumoPayload): Promise<Insumo | null> {
    saving.value = true
    clearErrors()
    try {
      const updated = await insumosApi.updateInsumo(id, payload)
      if (matchesCurrentFilter(updated)) {
        const exists = items.value.some((item) => item.id === id)
        items.value = exists
          ? items.value.map((item) => (item.id === id ? updated : item))
          : [...items.value, updated]
      } else {
        items.value = items.value.filter((item) => item.id !== id)
      }
      void useAlertasStore().refrescarResumen()
      return updated
    } catch (err) {
      applyError(err, 'No fue posible actualizar el insumo')
      return null
    } finally {
      saving.value = false
    }
  }

  async function toggleEstado(id: number, activo?: boolean): Promise<Insumo | null> {
    const current = items.value.find((item) => item.id === id)
    const nextActivo = activo ?? (current ? !current.activo : undefined)
    if (nextActivo === undefined) {
      error.value = 'Insumo no encontrado para cambiar estado'
      return null
    }

    saving.value = true
    clearErrors()
    try {
      const updated = await insumosApi.updateInsumoEstado(id, nextActivo)
      if (matchesCurrentFilter(updated)) {
        items.value = items.value.map((item) => (item.id === id ? updated : item))
      } else {
        items.value = items.value.filter((item) => item.id !== id)
      }
      return updated
    } catch (err) {
      applyError(err, 'No fue posible actualizar el estado del insumo')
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
    fetchInsumos,
    createInsumo,
    updateInsumo,
    toggleEstado,
  }
})
