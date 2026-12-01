<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { FlaskConical } from 'lucide-vue-next'
import { useToastStore } from '@/stores/toast'
import { formatCantidad, formatEstadoOperacion, formatFechaHora } from '@/utils/formatters'
import { useBarrilesStore } from '../store'
import {
  CAPACIDADES_BARRIL,
  ESTADOS_EMBARRILADO,
  type BarrilStock,
  type BarrilStockFilter,
  type CapacidadBarril,
  type Embarrilado,
  type EmbarriladosFilter,
  type EmbarrilarPayload,
  type EstadoEmbarrilado,
} from '../types'

const store = useBarrilesStore()
const toastStore = useToastStore()

const formCervezaId = ref<string>('')
const formCapacidadLitros = ref<CapacidadBarril>(CAPACIDADES_BARRIL[0])
const formCantidadBarriles = ref<string>('1')
const formObservacion = ref<string>('')
const localFormErrors = ref<Record<string, string>>({})

const stockFilterCervezaId = ref<string>('')
const stockFilterCapacidad = ref<string>('')

const filterCervezaId = ref<string>('')
const filterEstado = ref<EstadoEmbarrilado | ''>('')
const filterDesde = ref<string>('')
const filterHasta = ref<string>('')

const anularModalOpen = ref(false)
const embarriladoAAnular = ref<Embarrilado | null>(null)
const formMotivoAnulacion = ref('')
const localAnularErrors = ref<Record<string, string>>({})

const errorScope = ref<'page' | 'create' | 'anular'>('page')

const selectedCerveza = computed(() => {
  const id = Number(formCervezaId.value)
  if (!Number.isFinite(id) || id <= 0) {
    return null
  }
  return store.cervezasActivas.find((cerveza) => cerveza.id === id) ?? null
})

const cantidadBarrilesParsed = computed(() => {
  const raw = String(formCantidadBarriles.value).trim()
  if (!raw) {
    return 0
  }
  const parsed = Number(raw)
  if (!Number.isFinite(parsed) || parsed <= 0) {
    return 0
  }
  return parsed
})

const litrosRequeridos = computed(() => {
  if (cantidadBarrilesParsed.value <= 0) {
    return 0
  }
  return formCapacidadLitros.value * cantidadBarrilesParsed.value
})

const granelSuficiente = computed(() => {
  if (!selectedCerveza.value || litrosRequeridos.value <= 0) {
    return true
  }
  return litrosRequeridos.value <= selectedCerveza.value.stockLitros
})

const litrosFaltantes = computed(() => {
  if (!selectedCerveza.value || litrosRequeridos.value <= selectedCerveza.value.stockLitros) {
    return 0
  }
  return litrosRequeridos.value - selectedCerveza.value.stockLitros
})

const cervezaFilterOptions = computed(() => {
  const byId = new Map<number, string>()
  for (const cerveza of store.cervezasActivas) {
    byId.set(cerveza.id, cerveza.nombre)
  }
  for (const item of store.stock) {
    if (!byId.has(item.cervezaId)) {
      byId.set(item.cervezaId, item.cervezaNombre)
    }
  }
  for (const item of store.embarrilados) {
    if (!byId.has(item.cervezaId)) {
      byId.set(item.cervezaId, item.cervezaNombre)
    }
  }
  return Array.from(byId.entries())
    .map(([id, nombre]) => ({ id, nombre }))
    .sort((a, b) => a.nombre.localeCompare(b.nombre, 'es'))
})

function getLitrosEquivalentes(item: BarrilStock): number {
  if (item.litrosEquivalentes !== undefined && item.litrosEquivalentes !== null) {
    return Number(item.litrosEquivalentes)
  }
  return item.capacidadLitros * item.cantidadLlenos
}

function getCreateFieldError(field: string): string | undefined {
  if (localFormErrors.value[field]) {
    return localFormErrors.value[field]
  }
  if (errorScope.value === 'create') {
    return store.fieldErrors[field]
  }
  return undefined
}

function getAnularFieldError(field: string): string | undefined {
  if (localAnularErrors.value[field]) {
    return localAnularErrors.value[field]
  }
  if (errorScope.value === 'anular') {
    return store.fieldErrors[field]
  }
  return undefined
}

function validateCreateForm(): boolean {
  const errors: Record<string, string> = {}

  const cervezaId = Number(formCervezaId.value)
  if (!formCervezaId.value || !Number.isFinite(cervezaId) || cervezaId <= 0) {
    errors.cervezaId = 'Selecciona una cerveza activa.'
  }

  if (!CAPACIDADES_BARRIL.includes(formCapacidadLitros.value)) {
    errors.capacidadLitros = 'Selecciona una capacidad válida (20 L, 30 L o 50 L).'
  }

  const rawQty = String(formCantidadBarriles.value).trim()
  const qty = rawQty === '' ? Number.NaN : Number(rawQty)
  if (!Number.isInteger(qty) || qty < 1) {
    errors.cantidadBarriles = 'La cantidad de barriles debe ser un entero mayor o igual a 1.'
  }

  const obs = formObservacion.value.trim()
  if (obs.length > 255) {
    errors.observacion = 'La observación no puede superar los 255 caracteres.'
  }

  localFormErrors.value = errors
  return Object.keys(errors).length === 0
}

function resetCreateForm(): void {
  formCervezaId.value = ''
  formCapacidadLitros.value = CAPACIDADES_BARRIL[0]
  formCantidadBarriles.value = '1'
  formObservacion.value = ''
  localFormErrors.value = {}
}

async function handleEmbarrilarSubmit(): Promise<void> {
  errorScope.value = 'create'
  store.clearErrors()

  if (!validateCreateForm()) {
    return
  }

  const obs = formObservacion.value.trim()
  const payload: EmbarrilarPayload = {
    cervezaId: Number(formCervezaId.value),
    capacidadLitros: formCapacidadLitros.value,
    cantidadBarriles: Number(String(formCantidadBarriles.value).trim()),
    observacion: obs ? obs : null,
  }

  const created = await store.embarrilar(payload)
  if (created) {
    resetCreateForm()
    errorScope.value = 'page'
    const message = `Embarrilado #${created.id} registrado: ${created.cantidadBarriles} barril(es) de ${created.capacidadLitros} L de ${created.cervezaNombre} (${formatCantidad(created.litrosTotales)} L).`
    toastStore.success(message)
  }
}

function buildStockFilterPayload(): BarrilStockFilter {
  const next: BarrilStockFilter = {}

  if (stockFilterCervezaId.value !== '') {
    const parsed = Number(stockFilterCervezaId.value)
    if (Number.isFinite(parsed) && parsed > 0) {
      next.cervezaId = parsed
    }
  }

  if (stockFilterCapacidad.value !== '') {
    const parsedCap = Number(stockFilterCapacidad.value) as CapacidadBarril
    if (CAPACIDADES_BARRIL.includes(parsedCap)) {
      next.capacidadLitros = parsedCap
    }
  }

  return next
}

function handleStockFilterChange(): void {
  errorScope.value = 'page'
  void store.fetchStock(buildStockFilterPayload())
}

function handleClearStockFilters(): void {
  stockFilterCervezaId.value = ''
  stockFilterCapacidad.value = ''
  errorScope.value = 'page'
  void store.fetchStock({})
}

function buildEmbarriladosFilterPayload(): EmbarriladosFilter {
  const next: EmbarriladosFilter = {}

  if (filterCervezaId.value !== '') {
    const parsed = Number(filterCervezaId.value)
    if (Number.isFinite(parsed) && parsed > 0) {
      next.cervezaId = parsed
    }
  }

  if (filterEstado.value) {
    next.estado = filterEstado.value
  }

  const desde = filterDesde.value.trim()
  if (desde) {
    next.desde = desde
  }

  const hasta = filterHasta.value.trim()
  if (hasta) {
    next.hasta = hasta
  }

  return next
}

function handleEmbarriladosFilterChange(): void {
  errorScope.value = 'page'
  void store.fetchEmbarrilados(buildEmbarriladosFilterPayload())
}

function handleClearEmbarriladosFilters(): void {
  filterCervezaId.value = ''
  filterEstado.value = ''
  filterDesde.value = ''
  filterHasta.value = ''
  errorScope.value = 'page'
  void store.resetEmbarriladosFilters()
}

function openAnularModal(embarrilado: Embarrilado): void {
  store.clearErrors()
  localAnularErrors.value = {}
  formMotivoAnulacion.value = ''
  embarriladoAAnular.value = embarrilado
  errorScope.value = 'anular'
  anularModalOpen.value = true
}

function closeAnularModal(): void {
  anularModalOpen.value = false
  embarriladoAAnular.value = null
  formMotivoAnulacion.value = ''
  localAnularErrors.value = {}
  errorScope.value = 'page'
  store.clearErrors()
}

function validateAnularForm(): boolean {
  const errors: Record<string, string> = {}
  const motivo = formMotivoAnulacion.value.trim()

  if (!motivo) {
    errors.motivo = 'El motivo de anulación es obligatorio.'
  } else if (motivo.length > 255) {
    errors.motivo = 'El motivo no puede superar los 255 caracteres.'
  }

  localAnularErrors.value = errors
  return Object.keys(errors).length === 0
}

async function handleAnularSubmit(): Promise<void> {
  if (!embarriladoAAnular.value) {
    return
  }

  errorScope.value = 'anular'
  store.clearErrors()

  if (!validateAnularForm()) {
    return
  }

  const embarriladoId = embarriladoAAnular.value.id
  const updated = await store.anularEmbarrilado(embarriladoId, {
    motivo: formMotivoAnulacion.value.trim(),
  })

  if (updated) {
    closeAnularModal()
    toastStore.success(`Embarrilado #${embarriladoId} anulado correctamente.`)
  }
}

onMounted(() => {
  errorScope.value = 'page'
  void Promise.all([
    store.fetchCervezasActivas(),
    store.fetchStock(),
    store.fetchEmbarrilados(),
  ])
})
</script>

<template>
  <div class="grid grid-cols-1 items-start gap-6 xl:grid-cols-12">
    <section class="rounded-xl border border-stone-200 bg-white p-6 shadow-xs xl:sticky xl:top-20 xl:col-span-4">
      <div>
        <h2 class="text-lg font-semibold text-stone-900">Embarrilar cerveza</h2>
        <p class="text-sm text-stone-500">
          Pasa cerveza a barriles de 20, 30 o 50 L.
        </p>
      </div>

      <p
        v-if="errorScope === 'create' && store.error"
        data-testid="form-error"
        role="alert"
        class="mt-4 rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700"
      >
        {{ store.error }}
      </p>

      <form class="mt-5 space-y-4" novalidate @submit.prevent="handleEmbarrilarSubmit">
        <div class="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <div class="sm:col-span-2">
            <label for="embarrilar-cerveza" class="block text-xs font-medium text-stone-700">
              Cerveza
            </label>
            <select
              id="embarrilar-cerveza"
              v-model="formCervezaId"
              data-testid="select-cerveza"
              class="mt-1 w-full rounded-lg border border-stone-300 bg-white px-3 py-2 text-sm text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
            >
              <option value="">Selecciona una cerveza...</option>
              <option
                v-for="cerveza in store.cervezasActivas"
                :key="cerveza.id"
                :value="String(cerveza.id)"
              >
                {{ cerveza.nombre }} — {{ formatCantidad(cerveza.stockLitros) }} L
              </option>
            </select>
            <p
              v-if="getCreateFieldError('cervezaId')"
              data-testid="error-cervezaId"
              class="mt-1 text-xs text-red-600"
            >
              {{ getCreateFieldError('cervezaId') }}
            </p>
          </div>

          <div>
            <label for="embarrilar-capacidad" class="block text-xs font-medium text-stone-700">
              Tamaño del barril
            </label>
            <select
              id="embarrilar-capacidad"
              v-model.number="formCapacidadLitros"
              data-testid="select-capacidad"
              class="mt-1 w-full rounded-lg border border-stone-300 bg-white px-3 py-2 text-sm text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
            >
              <option v-for="capacidad in CAPACIDADES_BARRIL" :key="capacidad" :value="capacidad">
                {{ capacidad }} L
              </option>
            </select>
            <p
              v-if="getCreateFieldError('capacidadLitros')"
              data-testid="error-capacidadLitros"
              class="mt-1 text-xs text-red-600"
            >
              {{ getCreateFieldError('capacidadLitros') }}
            </p>
          </div>

          <div>
            <label for="embarrilar-cantidad" class="block text-xs font-medium text-stone-700">
              Cantidad de barriles
            </label>
            <input
              id="embarrilar-cantidad"
              v-model="formCantidadBarriles"
              type="number"
              min="1"
              step="1"
              data-testid="input-cantidad-barriles"
              placeholder="1"
              class="mt-1 w-full rounded-lg border border-stone-300 px-3 py-2 text-sm tabular-nums text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
            />
            <p
              v-if="getCreateFieldError('cantidadBarriles')"
              data-testid="error-cantidadBarriles"
              class="mt-1 text-xs text-red-600"
            >
              {{ getCreateFieldError('cantidadBarriles') }}
            </p>
          </div>

          <div class="sm:col-span-2">
            <label for="embarrilar-observacion" class="block text-xs font-medium text-stone-700">
              Nota (opcional)
            </label>
            <input
              id="embarrilar-observacion"
              v-model="formObservacion"
              type="text"
              maxlength="255"
              data-testid="input-observacion"
              placeholder="Ej. Embarrilado para cámara fría"
              class="mt-1 w-full rounded-lg border border-stone-300 px-3 py-2 text-sm text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
            />
            <p
              v-if="getCreateFieldError('observacion')"
              data-testid="error-observacion"
              class="mt-1 text-xs text-red-600"
            >
              {{ getCreateFieldError('observacion') }}
            </p>
          </div>
        </div>

        <div
          data-testid="calculo-litros-panel"
          class="flex flex-wrap items-center justify-between gap-4 rounded-lg border border-stone-200 bg-stone-50 px-4 py-3 text-sm"
        >
          <div class="flex flex-wrap items-center gap-6">
            <div>
              <span class="text-xs font-medium text-stone-500">Litros a usar</span>
              <p data-testid="litros-requeridos" class="font-semibold tabular-nums text-stone-900">
                {{ formatCantidad(litrosRequeridos) }} L
              </p>
            </div>
            <div>
              <span class="text-xs font-medium text-stone-500">Disponible</span>
              <p
                data-testid="saldo-granel-disponible"
                class="font-semibold tabular-nums text-stone-900"
              >
                {{ selectedCerveza ? `${formatCantidad(selectedCerveza.stockLitros)} L` : '—' }}
              </p>
            </div>
          </div>

          <span
            v-if="selectedCerveza && litrosRequeridos > 0"
            data-testid="calculo-estado"
            class="inline-flex rounded-full px-2.5 py-1 text-xs font-medium"
            :class="
              granelSuficiente
                ? 'bg-emerald-100 text-emerald-800'
                : 'bg-red-100 text-red-800'
            "
          >
            {{
              granelSuficiente
                ? `Alcanza (quedarán ${formatCantidad(selectedCerveza.stockLitros - litrosRequeridos)} L)`
                : `No alcanza (faltan ${formatCantidad(litrosFaltantes)} L)`
            }}
          </span>
        </div>

        <div class="flex items-center justify-end pt-1">
          <button
            type="submit"
            data-testid="submit-embarrilar-btn"
            :disabled="store.saving"
            class="w-full rounded-lg bg-amber-600 px-4 py-2 text-sm font-medium text-white transition hover:bg-amber-700 disabled:cursor-not-allowed disabled:opacity-60 sm:w-auto"
          >
            {{ store.saving ? 'Embarrilando...' : 'Embarrilar' }}
          </button>
        </div>
      </form>
    </section>

    <div class="space-y-6 xl:col-span-8">
      <section class="rounded-xl border border-stone-200 bg-white p-6 shadow-xs">
        <div class="flex flex-wrap items-center justify-between gap-4">
          <div>
            <h2 class="text-lg font-semibold text-stone-900">Barriles disponibles</h2>
            <p class="text-sm text-stone-500">
              Barriles llenos de 20, 30 y 50 L.
            </p>
          </div>
        </div>

        <div
          class="mt-5 grid grid-cols-1 gap-3 rounded-lg border border-stone-200 bg-stone-50 p-4 sm:grid-cols-3"
          aria-label="Filtros de barriles disponibles"
        >
          <div>
            <label for="stock-filter-cerveza" class="block text-xs font-medium text-stone-700">
              Cerveza
            </label>
            <select
              id="stock-filter-cerveza"
              v-model="stockFilterCervezaId"
              data-testid="stock-filter-cerveza"
              class="mt-1 w-full rounded-lg border border-stone-300 bg-white px-3 py-2 text-sm text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
              @change="handleStockFilterChange"
            >
              <option value="">Todas</option>
              <option v-for="c in cervezaFilterOptions" :key="c.id" :value="String(c.id)">
                {{ c.nombre }}
              </option>
            </select>
          </div>

          <div>
            <label for="stock-filter-capacidad" class="block text-xs font-medium text-stone-700">
              Tamaño
            </label>
            <select
              id="stock-filter-capacidad"
              v-model="stockFilterCapacidad"
              data-testid="stock-filter-capacidad"
              class="mt-1 w-full rounded-lg border border-stone-300 bg-white px-3 py-2 text-sm text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
              @change="handleStockFilterChange"
            >
              <option value="">Todas</option>
              <option v-for="capacidad in CAPACIDADES_BARRIL" :key="capacidad" :value="String(capacidad)">
                {{ capacidad }} L
              </option>
            </select>
          </div>

          <div class="flex items-end sm:justify-end">
            <button
              type="button"
              data-testid="stock-clear-filters-btn"
              class="w-full rounded-lg border border-stone-300 bg-white px-3.5 py-2 text-xs font-medium text-stone-700 transition hover:bg-stone-100 sm:w-auto"
              @click="handleClearStockFilters"
            >
              Limpiar filtros
            </button>
          </div>
        </div>

        <div class="mt-5 overflow-x-auto">
          <div
            v-if="store.loading && store.stock.length === 0"
            data-testid="stock-loading"
            class="space-y-2 py-2"
          >
            <div class="h-10 animate-pulse rounded-lg bg-stone-100" />
            <div class="h-10 animate-pulse rounded-lg bg-stone-100" />
          </div>

          <div
            v-else-if="store.stock.length === 0"
            data-testid="stock-empty"
            class="rounded-lg border border-dashed border-stone-200 bg-stone-50 px-4 py-8 text-center text-sm text-stone-500"
          >
            <p>Aún no hay barriles llenos registrados con los filtros actuales.</p>
            <p class="mt-1 text-xs text-stone-500">
              Si necesitas cerveza a granel disponible para embarrilar, prepara una receta primero.
            </p>
            <div class="mt-3">
              <RouterLink
                to="/produccion"
                data-testid="stock-empty-produccion-link"
                class="inline-flex items-center gap-1.5 rounded-lg border border-amber-300 bg-amber-50 px-3 py-1.5 text-xs font-medium text-amber-900 transition hover:bg-amber-100"
              >
                <FlaskConical :size="14" :stroke-width="1.75" aria-hidden="true" />
                <span>Ir a Producción</span>
              </RouterLink>
            </div>
          </div>

          <table
            v-else
            data-testid="stock-table"
            class="w-full border-collapse text-left text-sm transition-opacity"
            :class="store.loading ? 'opacity-60' : 'opacity-100'"
          >
            <thead>
              <tr class="border-b border-stone-200 text-xs font-semibold uppercase tracking-wide text-stone-500">
                <th class="py-3 pr-4">Cerveza</th>
                <th class="px-3 py-3">Tamaño</th>
                <th class="px-3 py-3 text-right">Barriles llenos</th>
                <th class="py-3 pl-3 text-right">Total litros</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-stone-100">
              <tr
                v-for="item in store.stock"
                :key="item.id"
                :data-testid="`stock-row-${item.id}`"
                class="hover:bg-stone-50"
              >
                <td class="py-3 pr-4 font-medium text-stone-900">
                  {{ item.cervezaNombre }}
                </td>
                <td class="px-3 py-3">
                  <span class="inline-flex rounded-full bg-amber-100 px-2.5 py-0.5 text-xs font-medium text-amber-800">
                    {{ item.capacidadLitros }} L
                  </span>
                </td>
                <td class="whitespace-nowrap px-3 py-3 text-right font-semibold tabular-nums text-stone-900">
                  {{ item.cantidadLlenos }}
                </td>
                <td class="whitespace-nowrap py-3 pl-3 text-right tabular-nums text-stone-700">
                  {{ formatCantidad(getLitrosEquivalentes(item)) }} L
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>

      <section class="rounded-xl border border-stone-200 bg-white p-6 shadow-xs">
        <div class="flex flex-wrap items-center justify-between gap-4">
          <div>
            <h2 class="text-lg font-semibold text-stone-900">Historial de embarrilados</h2>
            <p class="text-sm text-stone-500">
              Embarrilados realizados y anulados.
            </p>
          </div>
        </div>

        <div
          class="mt-5 grid grid-cols-1 gap-3 rounded-lg border border-stone-200 bg-stone-50 p-4 sm:grid-cols-2 lg:grid-cols-5"
          aria-label="Filtros de embarrilados"
        >
          <div>
            <label for="filter-cerveza" class="block text-xs font-medium text-stone-700">
              Cerveza
            </label>
            <select
              id="filter-cerveza"
              v-model="filterCervezaId"
              data-testid="filter-cerveza"
              class="mt-1 w-full rounded-lg border border-stone-300 bg-white px-3 py-2 text-sm text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
              @change="handleEmbarriladosFilterChange"
            >
              <option value="">Todas</option>
              <option v-for="c in cervezaFilterOptions" :key="c.id" :value="String(c.id)">
                {{ c.nombre }}
              </option>
            </select>
          </div>

          <div>
            <label for="filter-estado" class="block text-xs font-medium text-stone-700">
              Estado
            </label>
            <select
              id="filter-estado"
              v-model="filterEstado"
              data-testid="filter-estado"
              class="mt-1 w-full rounded-lg border border-stone-300 bg-white px-3 py-2 text-sm text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
              @change="handleEmbarriladosFilterChange"
            >
              <option value="">Todos</option>
              <option v-for="estado in ESTADOS_EMBARRILADO" :key="estado" :value="estado">
                {{ formatEstadoOperacion(estado) }}
              </option>
            </select>
          </div>

          <div>
            <label for="filter-desde" class="block text-xs font-medium text-stone-700">
              Desde
            </label>
            <input
              id="filter-desde"
              v-model="filterDesde"
              type="date"
              data-testid="filter-desde"
              class="mt-1 w-full rounded-lg border border-stone-300 bg-white px-3 py-2 text-sm text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
              @change="handleEmbarriladosFilterChange"
            />
          </div>

          <div>
            <label for="filter-hasta" class="block text-xs font-medium text-stone-700">
              Hasta
            </label>
            <input
              id="filter-hasta"
              v-model="filterHasta"
              type="date"
              data-testid="filter-hasta"
              class="mt-1 w-full rounded-lg border border-stone-300 bg-white px-3 py-2 text-sm text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
              @change="handleEmbarriladosFilterChange"
            />
          </div>

          <div class="flex items-end lg:justify-end">
            <button
              type="button"
              data-testid="clear-filters-btn"
              class="w-full rounded-lg border border-stone-300 bg-white px-3.5 py-2 text-xs font-medium text-stone-700 transition hover:bg-stone-100 lg:w-auto"
              @click="handleClearEmbarriladosFilters"
            >
              Limpiar filtros
            </button>
          </div>
        </div>

        <p
          v-if="errorScope === 'page' && store.error"
          data-testid="page-error"
          role="alert"
          class="mt-4 rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700"
        >
          {{ store.error }}
        </p>

        <div class="mt-5 overflow-x-auto">
          <div
            v-if="store.loading && store.embarrilados.length === 0"
            data-testid="embarrilados-loading"
            class="space-y-2 py-2"
          >
            <div class="h-10 animate-pulse rounded-lg bg-stone-100" />
            <div class="h-10 animate-pulse rounded-lg bg-stone-100" />
          </div>

          <div
            v-else-if="store.embarrilados.length === 0"
            data-testid="embarrilados-empty"
            class="rounded-lg border border-dashed border-stone-200 bg-stone-50 py-10 text-center text-sm text-stone-500"
          >
            No se encontraron embarrilados con los filtros actuales.
          </div>

          <table
            v-else
            data-testid="embarrilados-table"
            class="w-full border-collapse text-left text-sm transition-opacity"
            :class="store.loading ? 'opacity-60' : 'opacity-100'"
          >
            <thead>
              <tr class="border-b border-stone-200 text-xs font-semibold uppercase tracking-wide text-stone-500">
                <th class="py-3 pr-4">Fecha</th>
                <th class="px-3 py-3">Cerveza</th>
                <th class="px-3 py-3">Tamaño</th>
                <th class="px-3 py-3 text-right">Cantidad</th>
                <th class="px-3 py-3 text-right">Total litros</th>
                <th class="px-3 py-3">Estado</th>
                <th class="px-3 py-3">Nota / Motivo</th>
                <th class="py-3 pl-3 text-right">Acciones</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-stone-100">
              <tr
                v-for="item in store.embarrilados"
                :key="item.id"
                :data-testid="`embarrilado-row-${item.id}`"
                class="hover:bg-stone-50"
              >
                <td class="whitespace-nowrap py-3 pr-4 text-xs text-stone-600">
                  {{ formatFechaHora(item.fecha) }}
                </td>
                <td class="px-3 py-3 font-medium text-stone-900">
                  {{ item.cervezaNombre }}
                </td>
                <td class="whitespace-nowrap px-3 py-3 text-stone-700">
                  {{ item.capacidadLitros }} L
                </td>
                <td class="whitespace-nowrap px-3 py-3 text-right tabular-nums text-stone-900">
                  {{ item.cantidadBarriles }}
                </td>
                <td class="whitespace-nowrap px-3 py-3 text-right font-medium tabular-nums text-stone-900">
                  {{ formatCantidad(item.litrosTotales) }} L
                </td>
                <td class="px-3 py-3">
                  <span
                    :data-testid="`estado-badge-${item.id}`"
                    class="inline-flex rounded-full px-2.5 py-0.5 text-xs font-medium"
                    :class="
                      item.estado === 'ACTIVO'
                        ? 'bg-emerald-100 text-emerald-800'
                        : 'bg-red-100 text-red-800'
                    "
                  >
                    {{ formatEstadoOperacion(item.estado) }}
                  </span>
                </td>
                <td class="px-3 py-3 text-xs text-stone-600">
                  <template v-if="item.estado === 'ANULADO'">
                    <p class="font-medium text-red-700">
                      Anulado: {{ item.motivoAnulacion || 'Sin motivo' }}
                    </p>
                    <p v-if="item.observacion" class="text-stone-500">
                      Obs: {{ item.observacion }}
                    </p>
                  </template>
                  <template v-else>
                    {{ item.observacion?.trim() || '—' }}
                  </template>
                </td>
                <td class="py-3 pl-3 text-right">
                  <button
                    v-if="item.estado === 'ACTIVO'"
                    type="button"
                    :data-testid="`anular-btn-${item.id}`"
                    class="rounded-md border border-red-300 bg-white px-2.5 py-1 text-xs font-medium text-red-700 transition hover:bg-red-50"
                    @click="openAnularModal(item)"
                  >
                    Anular
                  </button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>
    </div>

    <div
      v-if="anularModalOpen && embarriladoAAnular"
      data-testid="anular-modal"
      class="fixed inset-0 z-50 flex items-center justify-center bg-stone-900/40 p-4"
      role="dialog"
      aria-modal="true"
      aria-labelledby="anular-modal-title"
    >
      <div class="w-full max-w-md rounded-xl border border-stone-200 bg-white p-6 shadow-lg">
        <div class="flex items-start justify-between gap-4">
          <div>
            <h3 id="anular-modal-title" class="text-base font-semibold text-stone-900">
              Anular embarrilado #{{ embarriladoAAnular.id }}
            </h3>
            <p class="mt-1 text-xs text-stone-500">
              Se descontarán
              <span class="font-medium text-stone-800">
                {{ embarriladoAAnular.cantidadBarriles }} barril(es) de {{ embarriladoAAnular.capacidadLitros }} L
              </span>
              de
              <span class="font-medium text-stone-800">{{ embarriladoAAnular.cervezaNombre }}</span>
              y volverán <span class="tabular-nums">{{ formatCantidad(embarriladoAAnular.litrosTotales) }} L</span> a granel.
            </p>
          </div>
          <button
            type="button"
            class="rounded-md p-1 text-stone-400 hover:bg-stone-100 hover:text-stone-600"
            aria-label="Cerrar modal"
            @click="closeAnularModal"
          >
            ✕
          </button>
        </div>

        <p
          v-if="errorScope === 'anular' && store.error"
          data-testid="anular-modal-error"
          role="alert"
          class="mt-4 rounded-lg border border-red-200 bg-red-50 px-3 py-2 text-xs text-red-700"
        >
          {{ store.error }}
        </p>

        <form class="mt-4 space-y-4" novalidate @submit.prevent="handleAnularSubmit">
          <div>
            <label for="embarrilado-motivo-anulacion" class="block text-xs font-medium text-stone-700">
              Motivo de anulación
            </label>
            <textarea
              id="embarrilado-motivo-anulacion"
              v-model="formMotivoAnulacion"
              rows="3"
              maxlength="255"
              required
              data-testid="input-motivo"
              placeholder="Ej. Error en capacidad o cantidad registrada"
              class="mt-1 w-full rounded-lg border border-stone-300 px-3 py-2 text-sm text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
            />
            <p
              v-if="getAnularFieldError('motivo')"
              data-testid="error-motivo"
              class="mt-1 text-xs text-red-600"
            >
              {{ getAnularFieldError('motivo') }}
            </p>
          </div>

          <div class="flex items-center justify-end gap-2 pt-2">
            <button
              type="button"
              data-testid="cancel-anular-btn"
              class="rounded-lg border border-stone-300 bg-white px-4 py-2 text-sm font-medium text-stone-700 transition hover:bg-stone-50"
              @click="closeAnularModal"
            >
              Cancelar
            </button>
            <button
              type="submit"
              data-testid="confirm-anular-btn"
              :disabled="store.saving"
              class="rounded-lg bg-red-600 px-4 py-2 text-sm font-medium text-white transition hover:bg-red-700 disabled:cursor-not-allowed disabled:opacity-60"
            >
              {{ store.saving ? 'Anulando...' : 'Confirmar anulación' }}
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>
