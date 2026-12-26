<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import ErrorBanner from '@/components/ErrorBanner.vue'
import { useModalA11y } from '@/composables/useModalA11y'
import { useToastStore } from '@/stores/toast'
import { debounce } from '@/utils/debounce'
import { formatCantidad } from '@/utils/formatters'
import { useRecetasStore, type ActivaFilter } from '../store'
import type { InsumoOption, Receta, RecetaPayload } from '../types'

interface FormInsumoLine {
  key: number
  insumoId: string
  cantidad: string
  fallbackNombre?: string
  fallbackUnidad?: string
}

const router = useRouter()
const store = useRecetasStore()
const toastStore = useToastStore()

const modalOpen = ref(false)
const nombreInputRef = ref<HTMLInputElement | null>(null)
const editingReceta = ref<Receta | null>(null)
const formNombre = ref('')
const formCervezaId = ref('')
const formLitrosRendimiento = ref('')
const formInsumos = ref<FormInsumoLine[]>([])
const localErrors = ref<Record<string, string>>({})
const duplicateInsumoMessage = ref<string | null>(null)
const lineErrors = ref<Record<number, string>>({})
let nextLineKey = 1

const estadoOptions: { value: ActivaFilter; label: string }[] = [
  { value: 'todas', label: 'Todas' },
  { value: 'activas', label: 'Activas' },
  { value: 'inactivas', label: 'Inactivas' },
]

const isEditing = computed(() => editingReceta.value !== null)

const cervezaFilterValue = computed({
  get: () => (store.cervezaFilter === null ? '' : String(store.cervezaFilter)),
  set: (value: string) => {
    if (!value) {
      store.cervezaFilter = null
      return
    }
    const parsed = Number(value)
    store.cervezaFilter = Number.isFinite(parsed) && parsed > 0 ? parsed : null
  },
})

const cervezaOptions = computed(() => {
  const options = [...store.cervezasActivas]
  const current = editingReceta.value
  if (current && !options.some((cerveza) => cerveza.id === current.cervezaId)) {
    options.push({
      id: current.cervezaId,
      nombre: `${current.cervezaNombre} (inactiva)`,
      estilo: null,
      stockLitros: 0,
      activo: false,
    })
  }
  return options
})

function getFieldError(field: string): string | undefined {
  return localErrors.value[field] ?? store.fieldErrors[field]
}

function getInsumoById(idValue: string): InsumoOption | undefined {
  const id = Number(idValue)
  if (!Number.isFinite(id) || id <= 0) {
    return undefined
  }
  return store.insumosActivos.find((insumo) => insumo.id === id)
}

function getLineOptions(line: FormInsumoLine): InsumoOption[] {
  const options = [...store.insumosActivos]
  const selectedId = Number(line.insumoId)
  if (
    Number.isFinite(selectedId) &&
    selectedId > 0 &&
    !options.some((insumo) => insumo.id === selectedId) &&
    line.fallbackNombre
  ) {
    options.push({
      id: selectedId,
      nombre: `${line.fallbackNombre} (inactivo)`,
      unidadMedida: line.fallbackUnidad ?? '',
      stockActual: 0,
      activo: false,
    })
  }
  return options
}

function getLineUnit(line: FormInsumoLine): string {
  const found = getInsumoById(line.insumoId)
  if (found) {
    return found.unidadMedida
  }
  return line.fallbackUnidad ?? '—'
}

function isInsumoUsedElsewhere(currentIndex: number, insumoId: number): boolean {
  const target = String(insumoId)
  return formInsumos.value.some(
    (line, idx) => idx !== currentIndex && line.insumoId === target,
  )
}

function createEmptyLine(): FormInsumoLine {
  return {
    key: nextLineKey++,
    insumoId: '',
    cantidad: '',
  }
}

function resetModalState(): void {
  localErrors.value = {}
  lineErrors.value = {}
  duplicateInsumoMessage.value = null
}

function openCreateModal(): void {
  store.clearErrors()
  resetModalState()
  editingReceta.value = null
  formNombre.value = ''
  formCervezaId.value = ''
  formLitrosRendimiento.value = ''
  formInsumos.value = [createEmptyLine()]
  modalOpen.value = true
}

function openEditModal(receta: Receta): void {
  store.clearErrors()
  resetModalState()
  editingReceta.value = receta
  formNombre.value = receta.nombre
  formCervezaId.value = String(receta.cervezaId)
  formLitrosRendimiento.value = String(receta.litrosRendimiento)
  formInsumos.value =
    receta.insumos.length > 0
      ? receta.insumos.map((item) => ({
          key: nextLineKey++,
          insumoId: String(item.insumoId),
          cantidad: String(item.cantidad),
          fallbackNombre: item.insumoNombre,
          fallbackUnidad: item.unidadMedida,
        }))
      : [createEmptyLine()]
  modalOpen.value = true
}

function closeModal(): void {
  modalOpen.value = false
  editingReceta.value = null
  resetModalState()
  store.clearErrors()
}

const { onBackdropClick } = useModalA11y(modalOpen, closeModal, nombreInputRef)

function addInsumoLine(): void {
  duplicateInsumoMessage.value = null
  delete localErrors.value.insumos
  formInsumos.value = [...formInsumos.value, createEmptyLine()]
}

function removeInsumoLine(index: number): void {
  duplicateInsumoMessage.value = null
  delete localErrors.value.insumos
  const nextLines = formInsumos.value.filter((_, idx) => idx !== index)
  formInsumos.value = nextLines
  const nextLineErrors: Record<number, string> = {}
  Object.entries(lineErrors.value).forEach(([rawIdx, msg]) => {
    const numIdx = Number(rawIdx)
    if (numIdx < index) {
      nextLineErrors[numIdx] = msg
    } else if (numIdx > index) {
      nextLineErrors[numIdx - 1] = msg
    }
  })
  lineErrors.value = nextLineErrors
}

function handleInsumoSelectChange(index: number, event: Event): void {
  const selectEl = event.target as HTMLSelectElement
  const nextValue = selectEl.value
  const currentLine = formInsumos.value[index]
  if (!currentLine) {
    return
  }

  duplicateInsumoMessage.value = null
  delete localErrors.value.insumos
  const nextLineErrors = { ...lineErrors.value }
  delete nextLineErrors[index]
  lineErrors.value = nextLineErrors

  if (nextValue === '') {
    currentLine.insumoId = ''
    return
  }

  const isDuplicate = formInsumos.value.some(
    (line, idx) => idx !== index && line.insumoId === nextValue,
  )

  if (isDuplicate) {
    const insumo = getInsumoById(nextValue)
    const insumoLabel = insumo ? insumo.nombre : `#${nextValue}`
    duplicateInsumoMessage.value = `El insumo "${insumoLabel}" ya fue seleccionado en otra línea. Elige un insumo distinto.`
    // Revert DOM select value immediately to block duplicate selection.
    selectEl.value = currentLine.insumoId
    return
  }

  currentLine.insumoId = nextValue
  const selected = getInsumoById(nextValue)
  if (selected) {
    currentLine.fallbackNombre = selected.nombre
    currentLine.fallbackUnidad = selected.unidadMedida
  }
}

function validateForm(): boolean {
  const errors: Record<string, string> = {}
  const perLineErrors: Record<number, string> = {}

  const trimmedNombre = formNombre.value.trim()
  if (!trimmedNombre) {
    errors.nombre = 'El nombre es obligatorio.'
  } else if (trimmedNombre.length > 120) {
    errors.nombre = 'El nombre no puede superar los 120 caracteres.'
  }

  const cervezaId = Number(formCervezaId.value)
  if (!formCervezaId.value || !Number.isFinite(cervezaId) || cervezaId <= 0) {
    errors.cervezaId = 'Selecciona una cerveza objetivo.'
  }

  const rawRendimiento = String(formLitrosRendimiento.value).trim()
  const litrosRendimiento = rawRendimiento === '' ? Number.NaN : Number(rawRendimiento)
  if (!Number.isFinite(litrosRendimiento) || litrosRendimiento <= 0) {
    errors.litrosRendimiento = 'El rendimiento en litros debe ser mayor que 0.'
  }

  if (formInsumos.value.length === 0) {
    errors.insumos = 'Debe agregar al menos un insumo a la receta.'
  } else {
    const seenInsumoIds = new Set<number>()
    formInsumos.value.forEach((line, index) => {
      const insumoId = Number(line.insumoId)
      const rawCantidad = String(line.cantidad).trim()
      const cantidad = rawCantidad === '' ? Number.NaN : Number(rawCantidad)

      if (!line.insumoId || !Number.isFinite(insumoId) || insumoId <= 0) {
        perLineErrors[index] = 'Selecciona un insumo.'
        return
      }
      if (seenInsumoIds.has(insumoId)) {
        perLineErrors[index] = 'Insumo duplicado en la receta.'
        errors.insumos = 'No se permiten insumos repetidos en una misma receta.'
        return
      }
      seenInsumoIds.add(insumoId)

      if (!Number.isFinite(cantidad) || cantidad <= 0) {
        perLineErrors[index] = 'La cantidad debe ser mayor que 0.'
      }
    })

    if (Object.keys(perLineErrors).length > 0 && !errors.insumos) {
      errors.insumos = 'Completa todos los insumos con cantidades mayores que 0.'
    }
  }

  localErrors.value = errors
  lineErrors.value = perLineErrors
  return Object.keys(errors).length === 0 && Object.keys(perLineErrors).length === 0
}

async function handleSubmit(): Promise<void> {
  if (store.saving) return
  store.clearErrors()
  duplicateInsumoMessage.value = null

  if (!validateForm()) {
    return
  }

  const payload: RecetaPayload = {
    nombre: formNombre.value.trim(),
    cervezaId: Number(formCervezaId.value),
    litrosRendimiento: Number(String(formLitrosRendimiento.value).trim()),
    insumos: formInsumos.value.map((line) => ({
      insumoId: Number(line.insumoId),
      cantidad: Number(String(line.cantidad).trim()),
    })),
  }

  const wasEditing = editingReceta.value !== null
  const result = editingReceta.value
    ? await store.updateReceta(editingReceta.value.id, payload)
    : await store.createReceta(payload)

  if (result) {
    closeModal()
    toastStore.success(
      wasEditing
        ? `Receta "${result.nombre}" actualizada.`
        : `Receta "${result.nombre}" creada.`,
    )
  }
}

const debouncedSearch = debounce(() => {
  void store.fetchRecetas()
}, 250)

function handleSearchInput(): void {
  debouncedSearch()
}

function handleEstadoFilter(filter: ActivaFilter): void {
  debouncedSearch.cancel()
  store.activaFilter = filter
  void store.fetchRecetas()
}

function handleCervezaFilterChange(): void {
  debouncedSearch.cancel()
  void store.fetchRecetas()
}

async function handleToggleEstado(receta: Receta): Promise<void> {
  if (store.saving) return
  const updated = await store.toggleEstado(receta.id, !receta.activa)
  if (updated) {
    toastStore.success(
      updated.activa
        ? `Receta "${updated.nombre}" activada.`
        : `Receta "${updated.nombre}" desactivada.`,
    )
  }
}

function handlePreparar(receta: Receta): void {
  if (!receta.activa) {
    return
  }
  void router.push({
    path: '/produccion',
    query: { recetaId: String(receta.id) },
  })
}

onMounted(() => {
  void Promise.all([store.fetchCatalogos(), store.fetchRecetas()])
})

onUnmounted(() => {
  debouncedSearch.cancel()
})
</script>

<template>
  <div class="space-y-6">
    <section class="rounded-xl border border-stone-200 bg-white p-6 shadow-xs">
      <div class="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h2 class="text-lg font-semibold text-stone-900">Recetas</h2>
          <p class="text-sm text-stone-500">
            Recetas con sus ingredientes y cuántos litros rinde cada una.
          </p>
        </div>

        <button
          type="button"
          data-testid="new-receta-btn"
          class="rounded-lg bg-amber-600 px-4 py-2 text-sm font-medium text-white transition hover:bg-amber-700"
          @click="openCreateModal"
        >
          Nueva receta
        </button>
      </div>

      <div class="mt-5 flex flex-wrap items-center gap-3">
        <div class="relative min-w-56 flex-1">
          <label for="recetas-search" class="sr-only">Buscar receta por nombre</label>
          <input
            id="recetas-search"
            v-model="store.searchQuery"
            type="search"
            data-testid="search-input"
            placeholder="Buscar receta por nombre..."
            class="w-full rounded-lg border border-stone-300 bg-white px-3 py-2 text-sm text-stone-900 placeholder:text-stone-400 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
            @input="handleSearchInput"
          />
        </div>

        <div class="min-w-48">
          <label for="recetas-filter-cerveza" class="sr-only">Filtrar por cerveza</label>
          <select
            id="recetas-filter-cerveza"
            v-model="cervezaFilterValue"
            data-testid="filter-cerveza"
            class="w-full rounded-lg border border-stone-300 bg-white px-3 py-2 text-sm text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
            @change="handleCervezaFilterChange"
          >
            <option value="">Todas las cervezas</option>
            <option
              v-for="cerveza in store.cervezasActivas"
              :key="cerveza.id"
              :value="String(cerveza.id)"
            >
              {{ cerveza.nombre }}
            </option>
          </select>
        </div>

        <div
          class="inline-flex rounded-lg border border-stone-200 bg-stone-100 p-1"
          role="group"
          aria-label="Filtrar por estado"
        >
          <button
            v-for="option in estadoOptions"
            :key="option.value"
            type="button"
            :data-testid="`filter-${option.value}`"
            :aria-pressed="store.activaFilter === option.value"
            class="rounded-md px-3 py-1.5 text-xs font-medium transition"
            :class="
              store.activaFilter === option.value
                ? 'bg-white text-stone-900 shadow-xs'
                : 'text-stone-600 hover:text-stone-900'
            "
            @click="handleEstadoFilter(option.value)"
          >
            {{ option.label }}
          </button>
        </div>
      </div>

      <ErrorBanner v-if="!modalOpen" :message="store.error" class="mt-4" />

      <div class="mt-5 overflow-x-auto">
        <div
          v-if="store.loading && store.items.length === 0"
          data-testid="recetas-loading"
          class="space-y-2 py-2"
        >
          <div class="h-12 animate-pulse rounded-lg bg-stone-100" />
          <div class="h-12 animate-pulse rounded-lg bg-stone-100" />
          <div class="h-12 animate-pulse rounded-lg bg-stone-100" />
        </div>

        <div
          v-else-if="store.items.length === 0"
          data-testid="recetas-empty"
          class="rounded-lg border border-dashed border-stone-200 bg-stone-50 px-4 py-10 text-center text-sm text-stone-500"
        >
          <p>No se encontraron recetas con los filtros actuales.</p>
          <p
            v-if="store.cervezasActivas.length === 0 || store.insumosActivos.length === 0"
            class="mt-1 text-xs text-stone-500"
          >
            Para crear una receta necesitas al menos una cerveza y un insumo activos.
          </p>
          <div class="mt-4 flex flex-wrap items-center justify-center gap-2">
            <RouterLink
              to="/cervezas"
              data-testid="recetas-empty-cervezas-link"
              class="rounded-lg border border-stone-300 bg-white px-3 py-1.5 text-xs font-medium text-stone-700 transition hover:bg-stone-100"
            >
              Ir a Cervezas
            </RouterLink>
            <RouterLink
              to="/insumos"
              data-testid="recetas-empty-insumos-link"
              class="rounded-lg border border-stone-300 bg-white px-3 py-1.5 text-xs font-medium text-stone-700 transition hover:bg-stone-100"
            >
              Ir a Insumos
            </RouterLink>
          </div>
        </div>

        <table
          v-else
          data-testid="recetas-table"
          class="w-full border-collapse text-left text-sm transition-opacity"
          :class="store.loading ? 'opacity-60' : 'opacity-100'"
        >
          <thead>
            <tr class="border-b border-stone-200 text-xs font-semibold uppercase tracking-wide text-stone-500">
              <th scope="col" class="py-3 pr-4">Nombre</th>
              <th scope="col" class="px-4 py-3">Cerveza</th>
              <th scope="col" class="px-4 py-3 text-right">Rinde</th>
              <th scope="col" class="px-4 py-3">Ingredientes</th>
              <th scope="col" class="px-4 py-3">Estado</th>
              <th scope="col" class="py-3 pl-4 text-right">Acciones</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-stone-100">
            <tr
              v-for="receta in store.items"
              :key="receta.id"
              :data-testid="`receta-row-${receta.id}`"
              class="align-top hover:bg-stone-50"
            >
              <td class="py-3 pr-4 font-medium text-stone-900">
                {{ receta.nombre }}
              </td>
              <td class="px-4 py-3 text-stone-700">
                {{ receta.cervezaNombre }}
              </td>
              <td
                :data-testid="`rendimiento-${receta.id}`"
                class="whitespace-nowrap px-4 py-3 text-right font-medium tabular-nums text-stone-900"
              >
                {{ formatCantidad(receta.litrosRendimiento) }} L
              </td>
              <td class="px-4 py-3">
                <ul :data-testid="`insumos-list-${receta.id}`" class="space-y-1 text-xs text-stone-700">
                  <li
                    v-for="item in receta.insumos"
                    :key="item.insumoId"
                    class="flex items-center justify-between gap-3"
                  >
                    <span class="font-medium text-stone-800">{{ item.insumoNombre }}</span>
                    <span class="whitespace-nowrap tabular-nums text-stone-600">
                      {{ formatCantidad(item.cantidad) }} {{ item.unidadMedida }}
                    </span>
                  </li>
                </ul>
              </td>
              <td class="px-4 py-3">
                <span
                  :data-testid="`estado-badge-${receta.id}`"
                  class="inline-flex rounded-full px-2.5 py-0.5 text-xs font-medium"
                  :class="
                    receta.activa
                      ? 'bg-emerald-100 text-emerald-800'
                      : 'bg-stone-200 text-stone-700'
                  "
                >
                  {{ receta.activa ? 'Activa' : 'Inactiva' }}
                </span>
              </td>
              <td class="py-3 pl-4 text-right">
                <div class="inline-flex items-center justify-end gap-2">
                  <button
                    v-if="receta.activa"
                    type="button"
                    :data-testid="`preparar-btn-${receta.id}`"
                    class="rounded-md bg-amber-600 px-2.5 py-1 text-xs font-medium text-white transition hover:bg-amber-700"
                    @click="handlePreparar(receta)"
                  >
                    Preparar
                  </button>
                  <button
                    type="button"
                    :data-testid="`edit-btn-${receta.id}`"
                    class="rounded-md border border-stone-300 bg-white px-2.5 py-1 text-xs font-medium text-stone-700 transition hover:bg-stone-100"
                    @click="openEditModal(receta)"
                  >
                    Editar
                  </button>
                  <button
                    type="button"
                    :data-testid="`toggle-btn-${receta.id}`"
                    :disabled="store.saving"
                    class="rounded-md border px-2.5 py-1 text-xs font-medium transition disabled:cursor-not-allowed disabled:opacity-60"
                    :class="
                      receta.activa
                        ? 'border-stone-300 bg-white text-stone-700 hover:bg-stone-100'
                        : 'border-amber-300 bg-amber-50 text-amber-800 hover:bg-amber-100'
                    "
                    @click="handleToggleEstado(receta)"
                  >
                    {{ receta.activa ? 'Desactivar' : 'Activar' }}
                  </button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <div
      v-if="modalOpen"
      data-testid="receta-modal"
      class="fixed inset-0 z-50 flex items-center justify-center bg-stone-900/40 p-4"
      role="dialog"
      aria-modal="true"
      :aria-labelledby="isEditing ? 'modal-title-edit' : 'modal-title-create'"
      @click="onBackdropClick"
    >
      <div class="max-h-[90vh] w-full max-w-2xl overflow-y-auto rounded-xl border border-stone-200 bg-white p-6 shadow-lg">
        <div class="flex items-start justify-between gap-4">
          <div>
            <h3
              :id="isEditing ? 'modal-title-edit' : 'modal-title-create'"
              class="text-base font-semibold text-stone-900"
            >
              {{ isEditing ? 'Editar receta' : 'Nueva receta' }}
            </h3>
            <p class="mt-1 text-xs text-stone-500">
              Indica la cerveza, los litros que rinde y sus ingredientes.
            </p>
          </div>
          <button
            type="button"
            class="rounded-md p-1 text-stone-400 hover:bg-stone-100 hover:text-stone-600"
            aria-label="Cerrar modal"
            @click="closeModal"
          >
            ✕
          </button>
        </div>

        <p
          v-if="store.error"
          data-testid="modal-error"
          role="alert"
          class="mt-4 rounded-lg border border-red-200 bg-red-50 px-3 py-2 text-xs text-red-700"
        >
          {{ store.error }}
        </p>

        <form class="mt-4 space-y-4" novalidate @submit.prevent="handleSubmit">
          <div class="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div class="sm:col-span-2">
              <label for="receta-nombre" class="block text-xs font-medium text-stone-700">
                Nombre de la receta
              </label>
              <input
                id="receta-nombre"
                ref="nombreInputRef"
                v-model="formNombre"
                type="text"
                maxlength="120"
                required
                data-testid="input-nombre"
                placeholder="Ej. Receta Amber Ale 200 L"
                :aria-invalid="getFieldError('nombre') ? 'true' : undefined"
                :aria-describedby="getFieldError('nombre') ? 'receta-nombre-error' : undefined"
                class="mt-1 w-full rounded-lg border border-stone-300 px-3 py-2 text-sm text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
              />
              <p
                v-if="getFieldError('nombre')"
                id="receta-nombre-error"
                data-testid="error-nombre"
                role="alert"
                class="mt-1 text-xs text-red-600"
              >
                {{ getFieldError('nombre') }}
              </p>
            </div>

            <div>
              <label for="receta-cerveza" class="block text-xs font-medium text-stone-700">
                Cerveza
              </label>
              <select
                id="receta-cerveza"
                v-model="formCervezaId"
                data-testid="select-cerveza"
                class="mt-1 w-full rounded-lg border border-stone-300 bg-white px-3 py-2 text-sm text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
              >
                <option value="">Selecciona una cerveza...</option>
                <option
                  v-for="cerveza in cervezaOptions"
                  :key="cerveza.id"
                  :value="String(cerveza.id)"
                >
                  {{ cerveza.nombre }}
                </option>
              </select>
              <p
                v-if="getFieldError('cervezaId')"
                data-testid="error-cervezaId"
                class="mt-1 text-xs text-red-600"
              >
                {{ getFieldError('cervezaId') }}
              </p>
            </div>

            <div>
              <label for="receta-rendimiento" class="block text-xs font-medium text-stone-700">
                Litros que rinde
              </label>
              <input
                id="receta-rendimiento"
                v-model="formLitrosRendimiento"
                type="number"
                min="0.001"
                step="0.001"
                required
                data-testid="input-litros-rendimiento"
                placeholder="0"
                class="mt-1 w-full rounded-lg border border-stone-300 px-3 py-2 text-sm text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
              />
              <p
                v-if="getFieldError('litrosRendimiento')"
                data-testid="error-litrosRendimiento"
                class="mt-1 text-xs text-red-600"
              >
                {{ getFieldError('litrosRendimiento') }}
              </p>
            </div>
          </div>

          <div class="rounded-lg border border-stone-200 bg-stone-50 p-4">
            <div class="flex flex-wrap items-center justify-between gap-2">
              <div>
                <h4 class="text-xs font-semibold uppercase tracking-wide text-stone-700">
                  Ingredientes
                </h4>
                <p class="text-xs text-stone-500">
                  Agrega al menos un insumo con cantidad mayor a 0, sin repetirlo.
                </p>
              </div>
              <button
                type="button"
                data-testid="add-insumo-btn"
                class="rounded-md border border-amber-300 bg-amber-50 px-3 py-1.5 text-xs font-medium text-amber-800 transition hover:bg-amber-100"
                @click="addInsumoLine"
              >
                + Agregar insumo
              </button>
            </div>

            <p
              v-if="duplicateInsumoMessage"
              data-testid="duplicate-insumo-error"
              role="alert"
              class="mt-3 rounded-lg border border-red-200 bg-red-50 px-3 py-2 text-xs font-medium text-red-700"
            >
              {{ duplicateInsumoMessage }}
            </p>

            <p
              v-if="getFieldError('insumos')"
              data-testid="error-insumos"
              role="alert"
              class="mt-3 rounded-lg border border-red-200 bg-red-50 px-3 py-2 text-xs text-red-700"
            >
              {{ getFieldError('insumos') }}
            </p>

            <div v-if="formInsumos.length === 0" class="mt-3 text-xs text-stone-500">
              No hay líneas de insumos. Haz clic en «+ Agregar insumo».
            </div>

            <div v-else class="mt-3 space-y-2.5">
              <div
                v-for="(line, index) in formInsumos"
                :key="line.key"
                :data-testid="`insumo-line-${index}`"
                class="rounded-lg border border-stone-200 bg-white p-3"
              >
                <div class="grid grid-cols-1 gap-2 sm:grid-cols-12 sm:items-end">
                  <div class="sm:col-span-6">
                    <label
                      :for="`receta-insumo-${index}`"
                      class="block text-xs font-medium text-stone-700"
                    >
                      Insumo
                    </label>
                    <select
                      :id="`receta-insumo-${index}`"
                      :value="line.insumoId"
                      :data-testid="`select-insumo-${index}`"
                      class="mt-1 w-full rounded-lg border border-stone-300 bg-white px-2.5 py-2 text-sm text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
                      @change="handleInsumoSelectChange(index, $event)"
                    >
                      <option value="">Selecciona un insumo...</option>
                      <option
                        v-for="insumo in getLineOptions(line)"
                        :key="insumo.id"
                        :value="String(insumo.id)"
                      >
                        {{ insumo.nombre }} ({{ insumo.unidadMedida }}){{
                          isInsumoUsedElsewhere(index, insumo.id) ? ' — ya seleccionado' : ''
                        }}
                      </option>
                    </select>
                  </div>

                  <div class="sm:col-span-3">
                    <label
                      :for="`receta-cantidad-${index}`"
                      class="block text-xs font-medium text-stone-700"
                    >
                      Cantidad
                    </label>
                    <input
                      :id="`receta-cantidad-${index}`"
                      v-model="line.cantidad"
                      type="number"
                      min="0.001"
                      step="0.001"
                      :data-testid="`input-cantidad-${index}`"
                      placeholder="0"
                      class="mt-1 w-full rounded-lg border border-stone-300 px-2.5 py-2 text-sm text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
                    />
                  </div>

                  <div class="sm:col-span-1">
                    <span class="block text-xs font-medium text-stone-500">Unidad</span>
                    <span
                      :data-testid="`insumo-unidad-${index}`"
                      class="mt-1 inline-flex h-9 w-full items-center justify-center rounded-lg border border-stone-200 bg-stone-50 px-2 font-mono text-xs text-stone-700"
                    >
                      {{ getLineUnit(line) }}
                    </span>
                  </div>

                  <div class="sm:col-span-2 sm:text-right">
                    <button
                      type="button"
                      :data-testid="`remove-insumo-btn-${index}`"
                      class="w-full rounded-lg border border-red-200 bg-white px-2.5 py-2 text-xs font-medium text-red-700 transition hover:bg-red-50"
                      @click="removeInsumoLine(index)"
                    >
                      Quitar
                    </button>
                  </div>
                </div>

                <p
                  v-if="lineErrors[index]"
                  :data-testid="`line-error-${index}`"
                  class="mt-1.5 text-xs text-red-600"
                >
                  {{ lineErrors[index] }}
                </p>
              </div>
            </div>
          </div>

          <div class="flex items-center justify-end gap-2 pt-2">
            <button
              type="button"
              data-testid="cancel-modal-btn"
              class="rounded-lg border border-stone-300 bg-white px-4 py-2 text-sm font-medium text-stone-700 transition hover:bg-stone-50"
              @click="closeModal"
            >
              Cancelar
            </button>
            <button
              type="submit"
              data-testid="submit-modal-btn"
              :disabled="store.saving"
              class="rounded-lg bg-amber-600 px-4 py-2 text-sm font-medium text-white transition hover:bg-amber-700 disabled:cursor-not-allowed disabled:opacity-60"
            >
              {{ store.saving ? 'Guardando...' : isEditing ? 'Guardar cambios' : 'Crear receta' }}
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>
