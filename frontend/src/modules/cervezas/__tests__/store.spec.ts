import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { ApiError } from '@/api/client'
import * as cervezasApi from '../api'
import { useCervezasStore } from '../store'
import type { Cerveza } from '../types'

function makeCerveza(overrides: Partial<Cerveza> = {}): Cerveza {
  return {
    id: 1,
    nombre: 'Murken Amber Ale',
    estilo: 'Amber Ale',
    stockLitros: 0,
    activo: true,
    createdAt: '2026-11-29T00:00:00Z',
    updatedAt: '2026-11-29T00:00:00Z',
    ...overrides,
  }
}

describe('useCervezasStore', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.restoreAllMocks()
  })

  it('lists cervezas applying activo and search query filters', async () => {
    const amber = makeCerveza()
    const listSpy = vi.spyOn(cervezasApi, 'listCervezas').mockResolvedValue([amber])

    const store = useCervezasStore()
    store.searchQuery = '  amber  '
    store.activoFilter = 'activos'

    await store.fetchCervezas()

    expect(listSpy).toHaveBeenCalledWith({ activo: true, q: 'amber' })
    expect(store.items).toEqual([amber])
    expect(store.loading).toBe(false)
    expect(store.error).toBeNull()

    store.activoFilter = 'inactivos'
    store.searchQuery = ''
    await store.fetchCervezas()

    expect(listSpy).toHaveBeenLastCalledWith({ activo: false })
  })

  it('creates a cerveza with 0.000 L and appends it to items', async () => {
    const created = makeCerveza({ id: 5, nombre: 'Murken IPA', estilo: 'American IPA', stockLitros: 0 })
    const createSpy = vi.spyOn(cervezasApi, 'createCerveza').mockResolvedValue(created)

    const store = useCervezasStore()
    const result = await store.createCerveza({
      nombre: 'Murken IPA',
      estilo: 'American IPA',
    })

    expect(createSpy).toHaveBeenCalledWith({
      nombre: 'Murken IPA',
      estilo: 'American IPA',
    })
    expect(result).toEqual(created)
    expect(store.items).toEqual([created])
    expect(store.saving).toBe(false)
  })

  it('updates an existing cerveza in items', async () => {
    const initial = makeCerveza({ id: 2, nombre: 'Murken Pale', estilo: 'Pale Ale', stockLitros: 120.5 })
    const updated = makeCerveza({
      id: 2,
      nombre: 'Murken Golden Pale',
      estilo: 'Golden Ale',
      stockLitros: 120.5,
    })
    vi.spyOn(cervezasApi, 'listCervezas').mockResolvedValue([initial])
    const updateSpy = vi.spyOn(cervezasApi, 'updateCerveza').mockResolvedValue(updated)

    const store = useCervezasStore()
    await store.fetchCervezas()

    const result = await store.updateCerveza(2, {
      nombre: 'Murken Golden Pale',
      estilo: 'Golden Ale',
    })

    expect(updateSpy).toHaveBeenCalledWith(2, {
      nombre: 'Murken Golden Pale',
      estilo: 'Golden Ale',
    })
    expect(result).toEqual(updated)
    expect(store.items).toEqual([updated])
  })

  it('toggles cerveza estado and updates list according to active filter', async () => {
    const active = makeCerveza({ id: 3, activo: true })
    const deactivated = makeCerveza({ id: 3, activo: false })
    vi.spyOn(cervezasApi, 'listCervezas').mockResolvedValue([active])
    const estadoSpy = vi.spyOn(cervezasApi, 'updateCervezaEstado').mockResolvedValue(deactivated)

    const store = useCervezasStore()
    await store.fetchCervezas()

    const result = await store.toggleEstado(3)
    expect(estadoSpy).toHaveBeenCalledWith(3, false)
    expect(result).toEqual(deactivated)
    expect(store.items[0]?.activo).toBe(false)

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
        estilo: 'El estilo no puede superar los 80 caracteres',
      },
    })
    vi.spyOn(cervezasApi, 'createCerveza').mockRejectedValue(apiError)

    const store = useCervezasStore()
    const result = await store.createCerveza({
      nombre: '',
      estilo: null,
    })

    expect(result).toBeNull()
    expect(store.error).toBe('Revisa los campos enviados')
    expect(store.fieldErrors).toEqual({
      nombre: 'El nombre es obligatorio',
      estilo: 'El estilo no puede superar los 80 caracteres',
    })

    store.clearErrors()
    expect(store.error).toBeNull()
    expect(store.fieldErrors).toEqual({})
  })

  it('captures HTTP 409 Conflict ProblemDetail on duplicate nombre', async () => {
    const conflictError = new ApiError('Conflicto', 409, {
      title: 'Conflicto',
      status: 409,
      detail: "Ya existe una cerveza con el nombre 'Murken Amber Ale'",
    })
    vi.spyOn(cervezasApi, 'updateCerveza').mockRejectedValue(conflictError)

    const store = useCervezasStore()
    const result = await store.updateCerveza(1, {
      nombre: 'Murken Amber Ale',
      estilo: 'Amber Ale',
    })

    expect(result).toBeNull()
    expect(store.error).toBe("Ya existe una cerveza con el nombre 'Murken Amber Ale'")
    expect(store.fieldErrors).toEqual({})
  })
})
