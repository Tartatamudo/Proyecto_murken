import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { ApiError } from '@/api/client'
import * as recetasApi from '../api'
import { useRecetasStore } from '../store'
import type { CervezaOption, InsumoOption, Receta } from '../types'

function makeCervezaOption(overrides: Partial<CervezaOption> = {}): CervezaOption {
  return {
    id: 1,
    nombre: 'Murken Amber Ale',
    estilo: 'Amber Ale',
    stockLitros: 120,
    activo: true,
    ...overrides,
  }
}

function makeInsumoOption(overrides: Partial<InsumoOption> = {}): InsumoOption {
  return {
    id: 10,
    nombre: 'Malta Pilsen',
    unidadMedida: 'kg',
    stockActual: 50,
    activo: true,
    ...overrides,
  }
}

function makeReceta(overrides: Partial<Receta> = {}): Receta {
  return {
    id: 1,
    nombre: 'Receta Amber Ale 200 L',
    cervezaId: 1,
    cervezaNombre: 'Murken Amber Ale',
    litrosRendimiento: 200,
    activa: true,
    insumos: [
      {
        insumoId: 10,
        insumoNombre: 'Malta Pilsen',
        unidadMedida: 'kg',
        cantidad: 42.5,
      },
      {
        insumoId: 11,
        insumoNombre: 'Lúpulo Cascade',
        unidadMedida: 'g',
        cantidad: 350,
      },
    ],
    createdAt: '2026-11-29T00:00:00Z',
    updatedAt: '2026-11-29T00:00:00Z',
    ...overrides,
  }
}

describe('useRecetasStore', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.restoreAllMocks()
  })

  it('fetches catalogos and lists recetas applying activa, cervezaId and search query filters', async () => {
    const cervezas = [makeCervezaOption()]
    const insumos = [makeInsumoOption(), makeInsumoOption({ id: 11, nombre: 'Lúpulo Cascade', unidadMedida: 'g' })]
    const receta = makeReceta()

    vi.spyOn(recetasApi, 'listCervezasActivas').mockResolvedValue(cervezas)
    vi.spyOn(recetasApi, 'listInsumosActivos').mockResolvedValue(insumos)
    const listSpy = vi.spyOn(recetasApi, 'listRecetas').mockResolvedValue([receta])

    const store = useRecetasStore()
    await store.fetchCatalogos()

    expect(store.cervezasActivas).toEqual(cervezas)
    expect(store.insumosActivos).toEqual(insumos)

    store.searchQuery = '  amber  '
    store.activaFilter = 'activas'
    store.cervezaFilter = 1
    await store.fetchRecetas()

    expect(listSpy).toHaveBeenCalledWith({ activa: true, cervezaId: 1, q: 'amber' })
    expect(store.items).toEqual([receta])
    expect(store.loading).toBe(false)
    expect(store.error).toBeNull()

    store.activaFilter = 'inactivas'
    store.cervezaFilter = null
    store.searchQuery = ''
    await store.fetchRecetas()

    expect(listSpy).toHaveBeenLastCalledWith({ activa: false })
  })

  it('creates a receta and appends it when matching active filters', async () => {
    const created = makeReceta({ id: 5, nombre: 'Receta IPA 100 L', cervezaId: 2, cervezaNombre: 'Murken IPA' })
    const createSpy = vi.spyOn(recetasApi, 'createReceta').mockResolvedValue(created)

    const store = useRecetasStore()
    const payload = {
      nombre: 'Receta IPA 100 L',
      cervezaId: 2,
      litrosRendimiento: 100,
      insumos: [
        { insumoId: 10, cantidad: 25 },
        { insumoId: 11, cantidad: 200 },
      ],
    }

    const result = await store.createReceta(payload)

    expect(createSpy).toHaveBeenCalledWith(payload)
    expect(result).toEqual(created)
    expect(store.items).toEqual([created])
    expect(store.saving).toBe(false)
  })

  it('updates an existing receta in items', async () => {
    const initial = makeReceta({ id: 2, nombre: 'Amber Inicial', litrosRendimiento: 150 })
    const updated = makeReceta({
      id: 2,
      nombre: 'Amber Ajustada',
      litrosRendimiento: 180,
      insumos: [{ insumoId: 10, insumoNombre: 'Malta Pilsen', unidadMedida: 'kg', cantidad: 48 }],
    })
    vi.spyOn(recetasApi, 'listRecetas').mockResolvedValue([initial])
    const updateSpy = vi.spyOn(recetasApi, 'updateReceta').mockResolvedValue(updated)

    const store = useRecetasStore()
    await store.fetchRecetas()

    const payload = {
      nombre: 'Amber Ajustada',
      cervezaId: 1,
      litrosRendimiento: 180,
      insumos: [{ insumoId: 10, cantidad: 48 }],
    }
    const result = await store.updateReceta(2, payload)

    expect(updateSpy).toHaveBeenCalledWith(2, payload)
    expect(result).toEqual(updated)
    expect(store.items).toEqual([updated])
  })

  it('toggles receta activa state and updates or filters items accordingly', async () => {
    const active = makeReceta({ id: 3, activa: true })
    const deactivated = makeReceta({ id: 3, activa: false })
    vi.spyOn(recetasApi, 'listRecetas').mockResolvedValue([active])
    const estadoSpy = vi.spyOn(recetasApi, 'updateRecetaEstado').mockResolvedValue(deactivated)

    const store = useRecetasStore()
    await store.fetchRecetas()

    const result = await store.toggleEstado(3)
    expect(estadoSpy).toHaveBeenCalledWith(3, false)
    expect(result).toEqual(deactivated)
    expect(store.items[0]?.activa).toBe(false)

    store.items = [active]
    store.activaFilter = 'activas'
    await store.toggleEstado(3, false)
    expect(store.items).toEqual([])
  })

  it('captures HTTP 400 ProblemDetail with field errors and clears them on clearErrors', async () => {
    const apiError = new ApiError('Error de validación', 400, {
      title: 'Solicitud inválida',
      status: 400,
      detail: 'Revisa los datos de la receta',
      errors: {
        nombre: 'El nombre es obligatorio',
        insumos: 'Debe incluir al menos un insumo sin duplicados',
      },
    })
    vi.spyOn(recetasApi, 'createReceta').mockRejectedValue(apiError)

    const store = useRecetasStore()
    const result = await store.createReceta({
      nombre: '',
      cervezaId: 1,
      litrosRendimiento: 100,
      insumos: [],
    })

    expect(result).toBeNull()
    expect(store.error).toBe('Revisa los datos de la receta')
    expect(store.fieldErrors).toEqual({
      nombre: 'El nombre es obligatorio',
      insumos: 'Debe incluir al menos un insumo sin duplicados',
    })

    store.clearErrors()
    expect(store.error).toBeNull()
    expect(store.fieldErrors).toEqual({})
  })

  it('captures HTTP 409 Conflict ProblemDetail on duplicate receta nombre', async () => {
    const conflictError = new ApiError('Conflicto', 409, {
      title: 'Conflicto',
      status: 409,
      detail: "Ya existe una receta con el nombre 'Receta Amber Ale 200 L'",
      errors: { nombre: 'Ya existe una receta con ese nombre' },
    })
    vi.spyOn(recetasApi, 'updateReceta').mockRejectedValue(conflictError)

    const store = useRecetasStore()
    const result = await store.updateReceta(1, {
      nombre: 'Receta Amber Ale 200 L',
      cervezaId: 1,
      litrosRendimiento: 200,
      insumos: [{ insumoId: 10, cantidad: 40 }],
    })

    expect(result).toBeNull()
    expect(store.error).toBe("Ya existe una receta con el nombre 'Receta Amber Ale 200 L'")
    expect(store.fieldErrors).toEqual({ nombre: 'Ya existe una receta con ese nombre' })
  })
})
