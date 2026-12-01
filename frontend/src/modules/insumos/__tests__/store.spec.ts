import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { ApiError } from '@/api/client'
import * as insumosApi from '../api'
import { useInsumosStore } from '../store'
import type { Insumo } from '../types'

function makeInsumo(overrides: Partial<Insumo> = {}): Insumo {
  return {
    id: 1,
    nombre: 'Malta Pilsen',
    unidadMedida: 'kg',
    stockActual: 0,
    stockMinimo: 10,
    activo: true,
    enAlerta: true,
    createdAt: '2026-11-29T00:00:00Z',
    updatedAt: '2026-11-29T00:00:00Z',
    ...overrides,
  }
}

describe('useInsumosStore', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.restoreAllMocks()
  })

  it('lists insumos applying activo and search query filters', async () => {
    const malta = makeInsumo()
    const listSpy = vi.spyOn(insumosApi, 'listInsumos').mockResolvedValue([malta])

    const store = useInsumosStore()
    store.searchQuery = '  malta  '
    store.activoFilter = 'activos'

    await store.fetchInsumos()

    expect(listSpy).toHaveBeenCalledWith({ activo: true, q: 'malta' })
    expect(store.items).toEqual([malta])
    expect(store.loading).toBe(false)
    expect(store.error).toBeNull()

    store.activoFilter = 'inactivos'
    store.searchQuery = ''
    await store.fetchInsumos()

    expect(listSpy).toHaveBeenLastCalledWith({ activo: false })
  })

  it('creates an insumo and appends it to items', async () => {
    const created = makeInsumo({ id: 5, nombre: 'Lúpulo Cascade', unidadMedida: 'g', stockMinimo: 250 })
    const createSpy = vi.spyOn(insumosApi, 'createInsumo').mockResolvedValue(created)

    const store = useInsumosStore()
    const result = await store.createInsumo({
      nombre: 'Lúpulo Cascade',
      unidadMedida: 'g',
      stockMinimo: 250,
    })

    expect(createSpy).toHaveBeenCalledWith({
      nombre: 'Lúpulo Cascade',
      unidadMedida: 'g',
      stockMinimo: 250,
    })
    expect(result).toEqual(created)
    expect(store.items).toEqual([created])
    expect(store.saving).toBe(false)
  })

  it('updates an existing insumo in items', async () => {
    const initial = makeInsumo({ id: 2, nombre: 'Levadura Ale', stockActual: 15, stockMinimo: 5, enAlerta: false })
    const updated = makeInsumo({
      id: 2,
      nombre: 'Levadura US-05',
      stockActual: 15,
      stockMinimo: 20,
      enAlerta: true,
    })
    vi.spyOn(insumosApi, 'listInsumos').mockResolvedValue([initial])
    const updateSpy = vi.spyOn(insumosApi, 'updateInsumo').mockResolvedValue(updated)

    const store = useInsumosStore()
    await store.fetchInsumos()

    const result = await store.updateInsumo(2, {
      nombre: 'Levadura US-05',
      unidadMedida: 'kg',
      stockMinimo: 20,
    })

    expect(updateSpy).toHaveBeenCalledWith(2, {
      nombre: 'Levadura US-05',
      unidadMedida: 'kg',
      stockMinimo: 20,
    })
    expect(result).toEqual(updated)
    expect(store.items).toEqual([updated])
  })

  it('toggles insumo estado and updates list according to active filter', async () => {
    const active = makeInsumo({ id: 3, activo: true })
    const deactivated = makeInsumo({ id: 3, activo: false })
    vi.spyOn(insumosApi, 'listInsumos').mockResolvedValue([active])
    const estadoSpy = vi.spyOn(insumosApi, 'updateInsumoEstado').mockResolvedValue(deactivated)

    const store = useInsumosStore()
    await store.fetchInsumos()

    const result = await store.toggleEstado(3)
    expect(estadoSpy).toHaveBeenCalledWith(3, false)
    expect(result).toEqual(deactivated)
    expect(store.items[0]?.activo).toBe(false)

    // When filtering strictly by activos, deactivating removes it from visible items
    store.items = [active]
    store.activoFilter = 'activos'
    await store.toggleEstado(3, false)
    expect(store.items).toEqual([])
  })

  it('captures HTTP 400 ProblemDetail with field errors and clears them on clearErrors', async () => {
    const apiError = new ApiError('Error de validación', 400, {
      title: 'Solicitud inválida',
      status: 400,
      detail: 'Revisa los campos enviados',
      errors: {
        nombre: 'El nombre es obligatorio',
        stockMinimo: 'Debe ser mayor o igual a 0',
      },
    })
    vi.spyOn(insumosApi, 'createInsumo').mockRejectedValue(apiError)

    const store = useInsumosStore()
    const result = await store.createInsumo({
      nombre: '',
      unidadMedida: 'kg',
      stockMinimo: -1,
    })

    expect(result).toBeNull()
    expect(store.error).toBe('Revisa los campos enviados')
    expect(store.fieldErrors).toEqual({
      nombre: 'El nombre es obligatorio',
      stockMinimo: 'Debe ser mayor o igual a 0',
    })

    store.clearErrors()
    expect(store.error).toBeNull()
    expect(store.fieldErrors).toEqual({})
  })

  it('captures HTTP 409 Conflict ProblemDetail on duplicate nombre', async () => {
    const conflictError = new ApiError('Conflicto', 409, {
      title: 'Conflicto',
      status: 409,
      detail: "Ya existe un insumo con el nombre 'Malta Pilsen'",
    })
    vi.spyOn(insumosApi, 'updateInsumo').mockRejectedValue(conflictError)

    const store = useInsumosStore()
    const result = await store.updateInsumo(1, {
      nombre: 'Malta Pilsen',
      unidadMedida: 'kg',
      stockMinimo: 10,
    })

    expect(result).toBeNull()
    expect(store.error).toBe("Ya existe un insumo con el nombre 'Malta Pilsen'")
    expect(store.fieldErrors).toEqual({})
  })
})
