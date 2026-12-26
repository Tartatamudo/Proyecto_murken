<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import ErrorBanner from '@/components/ErrorBanner.vue'
import { useModalA11y } from '@/composables/useModalA11y'
import { useToastStore } from '@/stores/toast'
import { debounce } from '@/utils/debounce'
import { formatCantidad } from '@/utils/formatters'
import { useCervezasStore, type ActivoFilter } from '../store'
import type { Cerveza, CervezaPayload } from '../types'

const store = useCervezasStore()
const toastStore = useToastStore()

const modalOpen = ref(false)
const nombreInputRef = ref<HTMLInputElement | null>(null)
const editingCerveza = ref<Cerveza | null>(null)
const formNombre = ref('')
const formEstilo = ref('')
const localErrors = ref<Record<string, string>>({})

const estadoOptions: { value: ActivoFilter; label: string }[] = [
  { value: 'todos', label: 'Todos' },
  { value: 'activos', label: 'Activas' },
  { value: 'inactivos', label: 'Inactivas' },
]

const isEditing = computed(() => editingCerveza.value !== null)

function formatEstilo(estilo: string | null): string {
  const trimmed = estilo?.trim()
  return trimmed ? trimmed : '—'
}

function getFieldError(field: string): string | undefined {
  return localErrors.value[field] ?? store.fieldErrors[field]
}

function openCreateModal(): void {
  store.clearErrors()
  localErrors.value = {}
  editingCerveza.value = null
  formNombre.value = ''
  formEstilo.value = ''
  modalOpen.value = true
}

function openEditModal(cerveza: Cerveza): void {
  store.clearErrors()
  localErrors.value = {}
  editingCerveza.value = cerveza
  formNombre.value = cerveza.nombre
  formEstilo.value = cerveza.estilo ?? ''
  modalOpen.value = true
}

function closeModal(): void {
  modalOpen.value = false
  editingCerveza.value = null
  localErrors.value = {}
  store.clearErrors()
}

const { onBackdropClick } = useModalA11y(modalOpen, closeModal, nombreInputRef)

function validateForm(): boolean {
  const errors: Record<string, string> = {}
  const trimmedNombre = formNombre.value.trim()
  const trimmedEstilo = formEstilo.value.trim()

  if (!trimmedNombre) {
    errors.nombre = 'El nombre es obligatorio.'
  } else if (trimmedNombre.length > 120) {
    errors.nombre = 'El nombre no puede superar los 120 caracteres.'
  }

  if (trimmedEstilo.length > 80) {
    errors.estilo = 'El estilo no puede superar los 80 caracteres.'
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

  const trimmedEstilo = formEstilo.value.trim()
  const payload: CervezaPayload = {
    nombre: formNombre.value.trim(),
    estilo: trimmedEstilo ? trimmedEstilo : null,
  }

  const wasEditing = editingCerveza.value !== null
  const result = editingCerveza.value
    ? await store.updateCerveza(editingCerveza.value.id, payload)
    : await store.createCerveza(payload)

  if (result) {
    closeModal()
    toastStore.success(
      wasEditing
        ? `Cerveza "${result.nombre}" actualizada.`
        : `Cerveza "${result.nombre}" creada.`,
    )
  }
}

const debouncedSearch = debounce(() => {
  void store.fetchCervezas()
}, 250)

function handleSearchInput(): void {
  debouncedSearch()
}

function handleEstadoFilter(filter: ActivoFilter): void {
  debouncedSearch.cancel()
  store.activoFilter = filter
  void store.fetchCervezas()
}

async function handleToggleEstado(cerveza: Cerveza): Promise<void> {
  if (store.saving) return
  const updated = await store.toggleEstado(cerveza.id, !cerveza.activo)
  if (updated) {
    toastStore.success(
      updated.activo
        ? `Cerveza "${updated.nombre}" activada.`
        : `Cerveza "${updated.nombre}" desactivada.`,
    )
  }
}

onMounted(() => {
  void store.fetchCervezas()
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
          <h2 class="text-lg font-semibold text-stone-900">Cervezas</h2>
          <p class="text-sm text-stone-500">
            Cervezas que elaboras y litros disponibles de cada una.
          </p>
        </div>

        <button
          type="button"
          data-testid="new-cerveza-btn"
          class="rounded-lg bg-amber-600 px-4 py-2 text-sm font-medium text-white transition hover:bg-amber-700"
          @click="openCreateModal"
        >
          Nueva cerveza
        </button>
      </div>

      <div class="mt-5 flex flex-wrap items-center justify-between gap-3">
        <div class="relative min-w-64 flex-1">
          <label for="cervezas-search" class="sr-only">Buscar cerveza por nombre</label>
          <input
            id="cervezas-search"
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
          data-testid="cervezas-loading"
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
          No se encontraron cervezas con los filtros actuales.
        </div>

        <table
          v-else
          data-testid="cervezas-table"
          class="w-full border-collapse text-left text-sm transition-opacity"
          :class="store.loading ? 'opacity-60' : 'opacity-100'"
        >
          <thead>
            <tr class="border-b border-stone-200 text-xs font-semibold uppercase tracking-wide text-stone-500">
              <th scope="col" class="py-3 pr-4">Nombre</th>
              <th scope="col" class="px-4 py-3">Estilo</th>
              <th scope="col" class="px-4 py-3 text-right">Disponible</th>
              <th scope="col" class="px-4 py-3">Estado</th>
              <th scope="col" class="py-3 pl-4 text-right">Acciones</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-stone-100">
            <tr
              v-for="cerveza in store.items"
              :key="cerveza.id"
              :data-testid="`cerveza-row-${cerveza.id}`"
              class="hover:bg-stone-50"
            >
              <td class="py-3 pr-4 font-medium text-stone-900">
                {{ cerveza.nombre }}
              </td>
              <td class="px-4 py-3 text-stone-600">
                {{ formatEstilo(cerveza.estilo) }}
              </td>
              <td
                :data-testid="`stock-litros-${cerveza.id}`"
                class="px-4 py-3 text-right font-medium tabular-nums text-stone-900"
              >
                {{ formatCantidad(cerveza.stockLitros) }} L
              </td>
              <td class="px-4 py-3">
                <span
                  :data-testid="`estado-badge-${cerveza.id}`"
                  class="inline-flex rounded-full px-2.5 py-0.5 text-xs font-medium"
                  :class="
                    cerveza.activo
                      ? 'bg-emerald-100 text-emerald-800'
                      : 'bg-stone-200 text-stone-700'
                  "
                >
                  {{ cerveza.activo ? 'Activa' : 'Inactiva' }}
                </span>
              </td>
              <td class="py-3 pl-4 text-right">
                <div class="inline-flex items-center gap-2">
                  <button
                    type="button"
                    :data-testid="`edit-btn-${cerveza.id}`"
                    class="rounded-md border border-stone-300 bg-white px-2.5 py-1 text-xs font-medium text-stone-700 transition hover:bg-stone-100"
                    @click="openEditModal(cerveza)"
                  >
                    Editar
                  </button>
                  <button
                    type="button"
                    :data-testid="`toggle-btn-${cerveza.id}`"
                    :disabled="store.saving"
                    class="rounded-md border px-2.5 py-1 text-xs font-medium transition disabled:cursor-not-allowed disabled:opacity-60"
                    :class="
                      cerveza.activo
                        ? 'border-stone-300 bg-white text-stone-700 hover:bg-stone-100'
                        : 'border-amber-300 bg-amber-50 text-amber-800 hover:bg-amber-100'
                    "
                    @click="handleToggleEstado(cerveza)"
                  >
                    {{ cerveza.activo ? 'Desactivar' : 'Activar' }}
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
      data-testid="cerveza-modal"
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
              {{ isEditing ? 'Editar cerveza' : 'Nueva cerveza' }}
            </h3>
            <p class="mt-1 text-xs text-stone-500">
              {{
                isEditing
                  ? 'Modifica el nombre o estilo de esta cerveza.'
                  : 'Agrega una nueva cerveza a tu lista.'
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
            <label for="cerveza-nombre" class="block text-xs font-medium text-stone-700">
              Nombre
            </label>
            <input
              id="cerveza-nombre"
              ref="nombreInputRef"
              v-model="formNombre"
              type="text"
              maxlength="120"
              required
              data-testid="input-nombre"
              placeholder="Ej. Murken Amber Ale"
              :aria-invalid="getFieldError('nombre') ? 'true' : undefined"
              :aria-describedby="getFieldError('nombre') ? 'cerveza-nombre-error' : undefined"
              class="mt-1 w-full rounded-lg border border-stone-300 px-3 py-2 text-sm text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
            />
            <p
              v-if="getFieldError('nombre')"
              id="cerveza-nombre-error"
              data-testid="error-nombre"
              role="alert"
              class="mt-1 text-xs text-red-600"
            >
              {{ getFieldError('nombre') }}
            </p>
          </div>

          <div>
            <label for="cerveza-estilo" class="block text-xs font-medium text-stone-700">
              Estilo (opcional)
            </label>
            <input
              id="cerveza-estilo"
              v-model="formEstilo"
              type="text"
              maxlength="80"
              data-testid="input-estilo"
              placeholder="Ej. Amber Ale"
              :aria-invalid="getFieldError('estilo') ? 'true' : undefined"
              :aria-describedby="getFieldError('estilo') ? 'cerveza-estilo-error' : undefined"
              class="mt-1 w-full rounded-lg border border-stone-300 px-3 py-2 text-sm text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
            />
            <p
              v-if="getFieldError('estilo')"
              id="cerveza-estilo-error"
              data-testid="error-estilo"
              role="alert"
              class="mt-1 text-xs text-red-600"
            >
              {{ getFieldError('estilo') }}
            </p>
          </div>

          <div
            data-testid="stock-readonly-notice"
            class="rounded-lg border border-stone-200 bg-stone-50 px-3 py-2.5 text-xs text-stone-600"
          >
            <template v-if="editingCerveza">
              Disponible actual:
              <span class="font-medium tabular-nums text-stone-800">
                {{ formatCantidad(editingCerveza.stockLitros) }} L
              </span>.
            </template>
            <template v-else>
              Al crearla empieza en 0 L.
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
              {{ store.saving ? 'Guardando...' : isEditing ? 'Guardar cambios' : 'Crear cerveza' }}
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>
