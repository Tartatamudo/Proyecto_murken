<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import ErrorBanner from '@/components/ErrorBanner.vue'
import { useModalA11y } from '@/composables/useModalA11y'
import { useToastStore } from '@/stores/toast'
import { debounce } from '@/utils/debounce'
import { formatCantidad } from '@/utils/formatters'
import { useInsumosStore, type ActivoFilter } from '../store'
import { UNIDADES_MEDIDA, type Insumo, type InsumoPayload, type UnidadMedida } from '../types'

const store = useInsumosStore()
const toastStore = useToastStore()

const modalOpen = ref(false)
const nombreInputRef = ref<HTMLInputElement | null>(null)
const editingInsumo = ref<Insumo | null>(null)
const formNombre = ref('')
const formUnidad = ref<UnidadMedida>('kg')
const formStockMinimo = ref<string | number>('0')
const localErrors = ref<Record<string, string>>({})

const estadoOptions: { value: ActivoFilter; label: string }[] = [
  { value: 'todos', label: 'Todos' },
  { value: 'activos', label: 'Activos' },
  { value: 'inactivos', label: 'Inactivos' },
]

const isEditing = computed(() => editingInsumo.value !== null)

function getFieldError(field: string): string | undefined {
  return localErrors.value[field] ?? store.fieldErrors[field]
}

function openCreateModal(): void {
  store.clearErrors()
  localErrors.value = {}
  editingInsumo.value = null
  formNombre.value = ''
  formUnidad.value = 'kg'
  formStockMinimo.value = '0'
  modalOpen.value = true
}

function openEditModal(insumo: Insumo): void {
  store.clearErrors()
  localErrors.value = {}
  editingInsumo.value = insumo
  formNombre.value = insumo.nombre
  formUnidad.value = insumo.unidadMedida
  formStockMinimo.value = String(insumo.stockMinimo)
  modalOpen.value = true
}

function closeModal(): void {
  modalOpen.value = false
  editingInsumo.value = null
  localErrors.value = {}
  store.clearErrors()
}

const { onBackdropClick } = useModalA11y(modalOpen, closeModal, nombreInputRef)

function validateForm(): boolean {
  const errors: Record<string, string> = {}
  const trimmedNombre = formNombre.value.trim()

  if (!trimmedNombre) {
    errors.nombre = 'El nombre es obligatorio.'
  } else if (trimmedNombre.length > 120) {
    errors.nombre = 'El nombre no puede superar los 120 caracteres.'
  }

  if (!UNIDADES_MEDIDA.includes(formUnidad.value)) {
    errors.unidadMedida = 'Selecciona una unidad de medida válida.'
  }

  const rawMin = String(formStockMinimo.value).trim()
  const parsedMin = rawMin === '' ? Number.NaN : Number(rawMin)
  if (!Number.isFinite(parsedMin) || parsedMin < 0) {
    errors.stockMinimo = 'El stock mínimo debe ser mayor o igual a 0.'
  }

  localErrors.value = errors
  return Object.keys(errors).length === 0
}

async function handleSubmit(): Promise<void> {
  if (store.saving) return
  store.clearErrors()
  if (!validateForm()) {
    return
  }

  const payload: InsumoPayload = {
    nombre: formNombre.value.trim(),
    unidadMedida: formUnidad.value,
    stockMinimo: Number(formStockMinimo.value),
  }

  const wasEditing = editingInsumo.value !== null
  const result = editingInsumo.value
    ? await store.updateInsumo(editingInsumo.value.id, payload)
    : await store.createInsumo(payload)

  if (result) {
    closeModal()
    toastStore.success(
      wasEditing
        ? `Insumo "${result.nombre}" actualizado.`
        : `Insumo "${result.nombre}" creado.`,
    )
  }
}

const debouncedSearch = debounce(() => {
  void store.fetchInsumos()
}, 250)

function handleSearchInput(): void {
  debouncedSearch()
}

function handleEstadoFilter(filter: ActivoFilter): void {
  debouncedSearch.cancel()
  store.activoFilter = filter
  void store.fetchInsumos()
}

async function handleToggleEstado(insumo: Insumo): Promise<void> {
  if (store.saving) return
  const updated = await store.toggleEstado(insumo.id, !insumo.activo)
  if (updated) {
    toastStore.success(
      updated.activo
        ? `Insumo "${updated.nombre}" activado.`
        : `Insumo "${updated.nombre}" desactivado.`,
    )
  }
}

onMounted(() => {
  void store.fetchInsumos()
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
          <h2 class="text-lg font-semibold text-stone-900">Insumos</h2>
          <p class="text-sm text-stone-500">
            Ingredientes y materiales que usas para elaborar cerveza.
          </p>
        </div>

        <button
          type="button"
          data-testid="new-insumo-btn"
          class="rounded-lg bg-amber-600 px-4 py-2 text-sm font-medium text-white transition hover:bg-amber-700"
          @click="openCreateModal"
        >
          Nuevo insumo
        </button>
      </div>

      <div class="mt-5 flex flex-wrap items-center justify-between gap-3">
        <div class="relative min-w-64 flex-1">
          <label for="insumos-search" class="sr-only">Buscar insumo por nombre</label>
          <input
            id="insumos-search"
            v-model="store.searchQuery"
            type="search"
            data-testid="search-input"
            placeholder="Buscar por nombre..."
            class="w-full rounded-lg border border-stone-300 bg-white px-3 py-2 text-sm text-stone-900 placeholder:text-stone-400 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
            @input="handleSearchInput"
          />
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
            :aria-pressed="store.activoFilter === option.value"
            class="rounded-md px-3 py-1.5 text-xs font-medium transition"
            :class="
              store.activoFilter === option.value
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
          data-testid="insumos-loading"
          class="space-y-2 py-2"
        >
          <div class="h-10 animate-pulse rounded-lg bg-stone-100" />
          <div class="h-10 animate-pulse rounded-lg bg-stone-100" />
          <div class="h-10 animate-pulse rounded-lg bg-stone-100" />
        </div>

        <div
          v-else-if="store.items.length === 0"
          class="rounded-lg border border-dashed border-stone-200 bg-stone-50 py-10 text-center text-sm text-stone-500"
        >
          No se encontraron insumos con los filtros actuales.
        </div>

        <table
          v-else
          data-testid="insumos-table"
          class="w-full border-collapse text-left text-sm transition-opacity"
          :class="store.loading ? 'opacity-60' : 'opacity-100'"
        >
          <thead>
            <tr class="border-b border-stone-200 text-xs font-semibold uppercase tracking-wide text-stone-500">
              <th scope="col" class="py-3 pr-4">Nombre</th>
              <th scope="col" class="px-4 py-3">Unidad</th>
              <th scope="col" class="px-4 py-3 text-right">Disponible</th>
              <th scope="col" class="px-4 py-3 text-right">Mínimo</th>
              <th scope="col" class="px-4 py-3">Estado</th>
              <th scope="col" class="px-4 py-3">Nivel</th>
              <th scope="col" class="py-3 pl-4 text-right">Acciones</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-stone-100">
            <tr
              v-for="insumo in store.items"
              :key="insumo.id"
              :data-testid="`insumo-row-${insumo.id}`"
              class="hover:bg-stone-50"
            >
              <td class="py-3 pr-4 font-medium text-stone-900">
                {{ insumo.nombre }}
              </td>
              <td class="px-4 py-3 text-stone-600">
                {{ insumo.unidadMedida }}
              </td>
              <td class="px-4 py-3 text-right font-semibold tabular-nums text-stone-900">
                {{ formatCantidad(insumo.stockActual) }}
              </td>
              <td class="px-4 py-3 text-right tabular-nums text-stone-700">
                {{ formatCantidad(insumo.stockMinimo) }}
              </td>
              <td class="px-4 py-3">
                <span
                  class="inline-flex rounded-full px-2.5 py-0.5 text-xs font-medium"
                  :class="
                    insumo.activo
                      ? 'bg-emerald-100 text-emerald-800'
                      : 'bg-stone-200 text-stone-700'
                  "
                >
                  {{ insumo.activo ? 'Activo' : 'Inactivo' }}
                </span>
              </td>
              <td class="px-4 py-3">
                <span
                  :data-testid="`alerta-badge-${insumo.id}`"
                  class="inline-flex rounded-full px-2.5 py-0.5 text-xs font-semibold"
                  :class="
                    insumo.enAlerta
                      ? 'bg-red-100 text-red-800'
                      : 'bg-emerald-100 text-emerald-800'
                  "
                >
                  {{ insumo.enAlerta ? 'Bajo mínimo' : 'Bien' }}
                </span>
              </td>
              <td class="py-3 pl-4 text-right">
                <div class="inline-flex items-center gap-2">
                  <button
                    type="button"
                    :data-testid="`edit-btn-${insumo.id}`"
                    class="rounded-md border border-stone-300 bg-white px-2.5 py-1 text-xs font-medium text-stone-700 transition hover:bg-stone-100"
                    @click="openEditModal(insumo)"
                  >
                    Editar
                  </button>
                  <button
                    type="button"
                    :data-testid="`toggle-btn-${insumo.id}`"
                    :disabled="store.saving"
                    class="rounded-md border px-2.5 py-1 text-xs font-medium transition disabled:cursor-not-allowed disabled:opacity-60"
                    :class="
                      insumo.activo
                        ? 'border-stone-300 bg-white text-stone-700 hover:bg-stone-100'
                        : 'border-amber-300 bg-amber-50 text-amber-800 hover:bg-amber-100'
                    "
                    @click="handleToggleEstado(insumo)"
                  >
                    {{ insumo.activo ? 'Desactivar' : 'Activar' }}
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
      data-testid="insumo-modal"
      class="fixed inset-0 z-50 flex items-center justify-center bg-stone-900/40 p-4"
      role="dialog"
      aria-modal="true"
      :aria-labelledby="isEditing ? 'modal-title-edit' : 'modal-title-create'"
      @click="onBackdropClick"
    >
      <div class="w-full max-w-md rounded-xl border border-stone-200 bg-white p-6 shadow-lg">
        <div class="flex items-start justify-between gap-4">
          <div>
            <h3
              :id="isEditing ? 'modal-title-edit' : 'modal-title-create'"
              class="text-base font-semibold text-stone-900"
            >
              {{ isEditing ? 'Editar insumo' : 'Nuevo insumo' }}
            </h3>
            <p class="mt-1 text-xs text-stone-500">
              {{
                isEditing
                  ? 'Modifica los datos de este insumo.'
                  : 'Agrega un nuevo ingrediente o material.'
              }}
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
          <div>
            <label for="insumo-nombre" class="block text-xs font-medium text-stone-700">
              Nombre
            </label>
            <input
              id="insumo-nombre"
              ref="nombreInputRef"
              v-model="formNombre"
              type="text"
              maxlength="120"
              required
              data-testid="input-nombre"
              placeholder="Ej. Malta Pilsen"
              :aria-invalid="getFieldError('nombre') ? 'true' : undefined"
              :aria-describedby="getFieldError('nombre') ? 'insumo-nombre-error' : undefined"
              class="mt-1 w-full rounded-lg border border-stone-300 px-3 py-2 text-sm text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
            />
            <p
              v-if="getFieldError('nombre')"
              id="insumo-nombre-error"
              data-testid="error-nombre"
              role="alert"
              class="mt-1 text-xs text-red-600"
            >
              {{ getFieldError('nombre') }}
            </p>
          </div>

          <div>
            <label for="insumo-unidad" class="block text-xs font-medium text-stone-700">
              Unidad de medida
            </label>
            <select
              id="insumo-unidad"
              v-model="formUnidad"
              data-testid="select-unidad"
              :aria-invalid="getFieldError('unidadMedida') ? 'true' : undefined"
              :aria-describedby="getFieldError('unidadMedida') ? 'insumo-unidad-error' : undefined"
              class="mt-1 w-full rounded-lg border border-stone-300 bg-white px-3 py-2 text-sm text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
            >
              <option v-for="unidad in UNIDADES_MEDIDA" :key="unidad" :value="unidad">
                {{ unidad }}
              </option>
            </select>
            <p
              v-if="getFieldError('unidadMedida')"
              id="insumo-unidad-error"
              data-testid="error-unidad"
              role="alert"
              class="mt-1 text-xs text-red-600"
            >
              {{ getFieldError('unidadMedida') }}
            </p>
          </div>

          <div>
            <label for="insumo-stock-minimo" class="block text-xs font-medium text-stone-700">
              Mínimo
            </label>
            <input
              id="insumo-stock-minimo"
              v-model="formStockMinimo"
              type="number"
              min="0"
              step="0.001"
              data-testid="input-stock-minimo"
              :aria-invalid="getFieldError('stockMinimo') ? 'true' : undefined"
              :aria-describedby="getFieldError('stockMinimo') ? 'insumo-stock-minimo-error' : undefined"
              class="mt-1 w-full rounded-lg border border-stone-300 px-3 py-2 text-sm text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
            />
            <p
              v-if="getFieldError('stockMinimo')"
              id="insumo-stock-minimo-error"
              data-testid="error-stock-minimo"
              role="alert"
              class="mt-1 text-xs text-red-600"
            >
              {{ getFieldError('stockMinimo') }}
            </p>
          </div>

          <div
            data-testid="stock-readonly-notice"
            class="rounded-lg border border-stone-200 bg-stone-50 px-3 py-2.5 text-xs text-stone-600"
          >
            <template v-if="editingInsumo">
              Disponible actual:
              <span class="font-medium tabular-nums text-stone-800">
                {{ formatCantidad(editingInsumo.stockActual) }} {{ editingInsumo.unidadMedida }}
              </span>.
            </template>
            <template v-else>
              Al crearlo empieza en 0 y cambia con tus compras y producción.
            </template>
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
              {{ store.saving ? 'Guardando...' : isEditing ? 'Guardar cambios' : 'Crear insumo' }}
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>
