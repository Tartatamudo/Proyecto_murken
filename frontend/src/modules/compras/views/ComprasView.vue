<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { Download } from 'lucide-vue-next'
import { useToastStore } from '@/stores/toast'
import { downloadCsv } from '@/utils/csv'
import { formatCantidad, formatEstadoOperacion, formatFechaHora, formatMoneda } from '@/utils/formatters'
import { useComprasStore } from '../store'
import {
  ESTADOS_COMPRA,
  type Compra,
  type CompraPayload,
  type ComprasFilter,
  type EstadoCompra,
} from '../types'

const route = useRoute()
const store = useComprasStore()
const toastStore = useToastStore()

const formInsumoId = ref<string>('')
const formCantidad = ref<string>('')
const formCostoUnitario = ref<string>('')
const formCostoTotal = ref<string>('')
const formObservacion = ref<string>('')
const localFormErrors = ref<Record<string, string>>({})

const filterInsumoId = ref<string>('')
const filterEstado = ref<EstadoCompra | ''>('')
const filterDesde = ref<string>('')
const filterHasta = ref<string>('')

const anularModalOpen = ref(false)
const compraAAnular = ref<Compra | null>(null)
const formMotivoAnulacion = ref('')
const localAnularErrors = ref<Record<string, string>>({})

const errorScope = ref<'page' | 'create' | 'anular'>('page')

const selectedInsumo = computed(() => {
  const id = Number(formInsumoId.value)
  if (!Number.isFinite(id) || id <= 0) {
    return null
  }
  return store.insumosActivos.find((insumo) => insumo.id === id) ?? null
})

function round2(value: number): number {
  return Math.round((value + Number.EPSILON) * 100) / 100
}

function parseRouteInsumoId(): number | null {
  const raw = Array.isArray(route.query.insumoId)
    ? route.query.insumoId[0]
    : route.query.insumoId
  if (!raw) {
    return null
  }
  const parsed = Number(raw)
  return Number.isInteger(parsed) && parsed > 0 ? parsed : null
}

function applyRouteInsumoPreselection(): void {
  const insumoId = parseRouteInsumoId()
  if (insumoId !== null && store.insumosActivos.some((insumo) => insumo.id === insumoId)) {
    formInsumoId.value = String(insumoId)
  }

  const rawCantidad = Array.isArray(route.query.cantidad)
    ? route.query.cantidad[0]
    : route.query.cantidad
  if (rawCantidad) {
    const parsedCantidad = Number(rawCantidad)
    if (Number.isFinite(parsedCantidad) && parsedCantidad > 0) {
      formCantidad.value = String(parsedCantidad)
    }
  }
}

const pageSize = 20
const currentPage = ref(1)

const comprasActivas = computed(() => store.items.filter((c) => c.estado === 'ACTIVA'))
const countActivas = computed(() => comprasActivas.value.length)
const countAnuladas = computed(() => store.items.length - countActivas.value)
const totalActivasMonto = computed(() =>
  comprasActivas.value.reduce((acc, c) => acc + c.costoTotal, 0),
)

const totalPages = computed(() => Math.max(1, Math.ceil(store.items.length / pageSize)))
const paginatedItems = computed(() => {
  const start = (currentPage.value - 1) * pageSize
  return store.items.slice(start, start + pageSize)
})

watch(
  () => store.items,
  () => {
    currentPage.value = 1
  },
)

function handleExportCsv(): void {
  if (store.items.length === 0) {
    return
  }
  downloadCsv(
    'murken-compras.csv',
    ['ID', 'Fecha', 'Insumo', 'Cantidad', 'Unidad', 'Costo unitario', 'Costo total', 'Estado', 'Observación', 'Motivo anulación'],
    store.items.map((c) => [
      c.id,
      formatFechaHora(c.fecha),
      c.insumoNombre,
      c.cantidad,
      c.unidadMedida,
      c.costoUnitario,
      c.costoTotal,
      formatEstadoOperacion(c.estado),
      c.observacion?.trim() || '',
      c.motivoAnulacion?.trim() || '',
    ]),
  )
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

function handleCantidadInput(): void {
  const qty = Number(String(formCantidad.value).trim())
  const unitRaw = String(formCostoUnitario.value).trim()
  const unit = unitRaw === '' ? Number.NaN : Number(unitRaw)
  if (Number.isFinite(qty) && qty > 0 && Number.isFinite(unit) && unit >= 0) {
    formCostoTotal.value = String(round2(qty * unit))
  }
}

function handleCostoUnitarioInput(): void {
  const qty = Number(String(formCantidad.value).trim())
  const unitRaw = String(formCostoUnitario.value).trim()
  const unit = unitRaw === '' ? Number.NaN : Number(unitRaw)
  if (Number.isFinite(qty) && qty > 0 && Number.isFinite(unit) && unit >= 0) {
    formCostoTotal.value = String(round2(qty * unit))
  }
}

function handleCostoTotalInput(): void {
  const qty = Number(String(formCantidad.value).trim())
  const totalRaw = String(formCostoTotal.value).trim()
  const total = totalRaw === '' ? Number.NaN : Number(totalRaw)
  if (Number.isFinite(qty) && qty > 0 && Number.isFinite(total) && total >= 0) {
    formCostoUnitario.value = String(round2(total / qty))
  }
}

function validateCreateForm(): boolean {
  const errors: Record<string, string> = {}

  const insumoId = Number(formInsumoId.value)
  if (!formInsumoId.value || !Number.isFinite(insumoId) || insumoId <= 0) {
    errors.insumoId = 'Selecciona un insumo activo.'
  }

  const rawQty = String(formCantidad.value).trim()
  const cantidad = rawQty === '' ? Number.NaN : Number(rawQty)
  if (!Number.isFinite(cantidad) || cantidad <= 0) {
    errors.cantidad = 'La cantidad debe ser mayor que 0.'
  }

  const rawUnit = String(formCostoUnitario.value).trim()
  const costoUnitario = rawUnit === '' ? Number.NaN : Number(rawUnit)
  if (!Number.isFinite(costoUnitario) || costoUnitario < 0) {
    errors.costoUnitario = 'El costo unitario debe ser mayor o igual a 0.'
  }

  const rawTotal = String(formCostoTotal.value).trim()
  const costoTotal = rawTotal === '' ? Number.NaN : Number(rawTotal)
  if (!Number.isFinite(costoTotal) || costoTotal < 0) {
    errors.costoTotal = 'El costo total debe ser mayor o igual a 0.'
  }

  const obs = formObservacion.value.trim()
  if (obs.length > 255) {
    errors.observacion = 'La observación no puede superar los 255 caracteres.'
  }

  localFormErrors.value = errors
  return Object.keys(errors).length === 0
}

function resetCreateForm(): void {
  formInsumoId.value = ''
  formCantidad.value = ''
  formCostoUnitario.value = ''
  formCostoTotal.value = ''
  formObservacion.value = ''
  localFormErrors.value = {}
}

async function handleCreateSubmit(): Promise<void> {
  errorScope.value = 'create'
  store.clearErrors()

  if (!validateCreateForm()) {
    return
  }

  const obs = formObservacion.value.trim()
  const payload: CompraPayload = {
    insumoId: Number(formInsumoId.value),
    cantidad: Number(String(formCantidad.value).trim()),
    costoUnitario: round2(Number(String(formCostoUnitario.value).trim())),
    costoTotal: round2(Number(String(formCostoTotal.value).trim())),
    observacion: obs ? obs : null,
  }

  const created = await store.registrarCompra(payload)
  if (created) {
    resetCreateForm()
    errorScope.value = 'page'
    toastStore.success(`Compra de ${created.insumoNombre} registrada correctamente.`)
  }
}

function buildFilterPayload(): ComprasFilter {
  const next: ComprasFilter = {}

  if (filterInsumoId.value !== '') {
    const parsed = Number(filterInsumoId.value)
    if (Number.isFinite(parsed) && parsed > 0) {
      next.insumoId = parsed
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

function handleFilterChange(): void {
  errorScope.value = 'page'
  void store.fetchCompras(buildFilterPayload())
}

function handleClearFilters(): void {
  filterInsumoId.value = ''
  filterEstado.value = ''
  filterDesde.value = ''
  filterHasta.value = ''
  errorScope.value = 'page'
  void store.resetFilters()
}

function openAnularModal(compra: Compra): void {
  store.clearErrors()
  localAnularErrors.value = {}
  formMotivoAnulacion.value = ''
  compraAAnular.value = compra
  errorScope.value = 'anular'
  anularModalOpen.value = true
}

function closeAnularModal(): void {
  anularModalOpen.value = false
  compraAAnular.value = null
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
  if (!compraAAnular.value) {
    return
  }

  errorScope.value = 'anular'
  store.clearErrors()

  if (!validateAnularForm()) {
    return
  }

  const compraId = compraAAnular.value.id
  const updated = await store.anularCompra(compraId, {
    motivo: formMotivoAnulacion.value.trim(),
  })

  if (updated) {
    closeAnularModal()
    toastStore.success(`Compra #${compraId} anulada correctamente.`)
  }
}

watch(
  () => [route.query.insumoId, route.query.cantidad],
  () => {
    applyRouteInsumoPreselection()
  },
)

onMounted(async () => {
  errorScope.value = 'page'
  await Promise.all([store.fetchInsumosActivos(), store.fetchCompras()])
  applyRouteInsumoPreselection()
})
</script>

<template>
  <div class="grid grid-cols-1 items-start gap-6 xl:grid-cols-12">
    <section class="rounded-xl border border-stone-200 bg-white p-6 shadow-xs xl:sticky xl:top-20 xl:col-span-4">
      <div>
        <h2 class="text-lg font-semibold text-stone-900">Nueva compra</h2>
        <p class="text-sm text-stone-500">
          Suma ingredientes a tu inventario.
        </p>
      </div>

      <p
        v-if="errorScope === 'create' && store.error"
        data-testid="form-error"
        class="mt-4 rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700"
      >
        {{ store.error }}
      </p>

      <form class="mt-5 space-y-4" novalidate @submit.prevent="handleCreateSubmit">
        <div class="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <div class="sm:col-span-2">
            <label for="compra-insumo" class="block text-xs font-medium text-stone-700">
              Insumo
            </label>
            <select
              id="compra-insumo"
              v-model="formInsumoId"
              data-testid="select-insumo"
              class="mt-1 w-full rounded-lg border border-stone-300 bg-white px-3 py-2 text-sm text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
            >
              <option value="">Selecciona un insumo...</option>
              <option
                v-for="insumo in store.insumosActivos"
                :key="insumo.id"
                :value="String(insumo.id)"
              >
                {{ insumo.nombre }} ({{ insumo.unidadMedida }} — Disponible: {{ formatCantidad(insumo.stockActual) }})
              </option>
            </select>
            <p
              v-if="selectedInsumo"
              data-testid="selected-insumo-info"
              class="mt-1 text-xs text-stone-500"
            >
              Unidad: <span class="font-medium text-stone-700">{{ selectedInsumo.unidadMedida }}</span> ·
              Disponible: <span class="font-medium tabular-nums text-stone-700">{{ formatCantidad(selectedInsumo.stockActual) }}</span>
            </p>
            <p
              v-if="getCreateFieldError('insumoId')"
              data-testid="error-insumoId"
              class="mt-1 text-xs text-red-600"
            >
              {{ getCreateFieldError('insumoId') }}
            </p>
          </div>

          <div class="sm:col-span-2">
            <label for="compra-cantidad" class="block text-xs font-medium text-stone-700">
              Cantidad {{ selectedInsumo ? `(${selectedInsumo.unidadMedida})` : '' }}
            </label>
            <input
              id="compra-cantidad"
              v-model="formCantidad"
              type="number"
              min="0.001"
              step="0.001"
              data-testid="input-cantidad"
              placeholder="0"
              class="mt-1 w-full rounded-lg border border-stone-300 px-3 py-2 text-sm tabular-nums text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
              @input="handleCantidadInput"
            />
            <p
              v-if="getCreateFieldError('cantidad')"
              data-testid="error-cantidad"
              class="mt-1 text-xs text-red-600"
            >
              {{ getCreateFieldError('cantidad') }}
            </p>
          </div>

          <div>
            <label for="compra-costo-unitario" class="block text-xs font-medium text-stone-700">
              Costo unitario ($)
            </label>
            <input
              id="compra-costo-unitario"
              v-model="formCostoUnitario"
              type="number"
              min="0"
              step="0.01"
              data-testid="input-costo-unitario"
              placeholder="0"
              class="mt-1 w-full rounded-lg border border-stone-300 px-3 py-2 text-sm tabular-nums text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
              @input="handleCostoUnitarioInput"
            />
            <p
              v-if="getCreateFieldError('costoUnitario')"
              data-testid="error-costoUnitario"
              class="mt-1 text-xs text-red-600"
            >
              {{ getCreateFieldError('costoUnitario') }}
            </p>
          </div>

          <div>
            <label for="compra-costo-total" class="block text-xs font-medium text-stone-700">
              Costo total ($)
            </label>
            <input
              id="compra-costo-total"
              v-model="formCostoTotal"
              type="number"
              min="0"
              step="0.01"
              data-testid="input-costo-total"
              placeholder="0"
              class="mt-1 w-full rounded-lg border border-stone-300 px-3 py-2 text-sm tabular-nums text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
              @input="handleCostoTotalInput"
            />
            <p
              v-if="getCreateFieldError('costoTotal')"
              data-testid="error-costoTotal"
              class="mt-1 text-xs text-red-600"
            >
              {{ getCreateFieldError('costoTotal') }}
            </p>
          </div>

          <div class="sm:col-span-2">
            <label for="compra-observacion" class="block text-xs font-medium text-stone-700">
              Nota (opcional)
            </label>
            <input
              id="compra-observacion"
              v-model="formObservacion"
              type="text"
              maxlength="255"
              data-testid="input-observacion"
              placeholder="Ej. Reposición mensual de malta base"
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

        <div class="flex items-center justify-end pt-1">
          <button
            type="submit"
            data-testid="submit-compra-btn"
            :disabled="store.saving"
            class="w-full rounded-lg bg-amber-600 px-4 py-2 text-sm font-medium text-white transition hover:bg-amber-700 disabled:cursor-not-allowed disabled:opacity-60 sm:w-auto"
          >
            {{ store.saving ? 'Registrando...' : 'Registrar compra' }}
          </button>
        </div>
      </form>
    </section>

    <section class="rounded-xl border border-stone-200 bg-white p-6 shadow-xs xl:col-span-8">
      <div class="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h2 class="text-lg font-semibold text-stone-900">Historial de compras</h2>
          <p class="text-sm text-stone-500">
            Compras realizadas y anuladas.
          </p>
        </div>
        <button
          type="button"
          data-testid="export-compras-csv"
          :disabled="store.items.length === 0"
          class="inline-flex items-center gap-2 rounded-lg border border-stone-300 bg-white px-3.5 py-2 text-xs font-semibold text-stone-700 transition-colors hover:bg-stone-50 disabled:cursor-not-allowed disabled:opacity-50"
          @click="handleExportCsv"
        >
          <Download class="h-4 w-4" />
          Exportar CSV
        </button>
      </div>

      <div
        class="mt-5 grid grid-cols-1 gap-3 rounded-lg border border-stone-200 bg-stone-50 p-4 sm:grid-cols-2 lg:grid-cols-5"
        aria-label="Filtros de compras"
      >
        <div>
          <label for="filter-insumo" class="block text-xs font-medium text-stone-700">
            Insumo
          </label>
          <select
            id="filter-insumo"
            v-model="filterInsumoId"
            data-testid="filter-insumo"
            class="mt-1 w-full rounded-lg border border-stone-300 bg-white px-3 py-2 text-sm text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
            @change="handleFilterChange"
          >
            <option value="">Todos</option>
            <option
              v-for="insumo in store.insumosActivos"
              :key="insumo.id"
              :value="String(insumo.id)"
            >
              {{ insumo.nombre }}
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
            @change="handleFilterChange"
          >
            <option value="">Todos</option>
            <option v-for="estado in ESTADOS_COMPRA" :key="estado" :value="estado">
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
            @change="handleFilterChange"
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
            @change="handleFilterChange"
          />
        </div>

        <div class="flex items-end lg:justify-end">
          <button
            type="button"
            data-testid="clear-filters-btn"
            class="w-full rounded-lg border border-stone-300 bg-white px-3.5 py-2 text-xs font-medium text-stone-700 transition hover:bg-stone-100 lg:w-auto"
            @click="handleClearFilters"
          >
            Limpiar filtros
          </button>
        </div>
      </div>

      <p
        v-if="errorScope === 'page' && store.error"
        data-testid="page-error"
        class="mt-4 rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700"
      >
        {{ store.error }}
      </p>

      <!-- Summary bar (A3) -->
      <div
        v-if="store.items.length > 0"
        data-testid="compras-summary"
        class="mt-4 flex flex-wrap items-center justify-between gap-3 rounded-lg border border-stone-200 bg-stone-50/70 px-4 py-2.5 text-xs text-stone-700"
      >
        <div class="flex flex-wrap items-center gap-4">
          <span>
            Registros:
            <strong class="tabular-nums text-stone-900">{{ store.items.length }}</strong>
            <span class="text-stone-500">({{ countActivas }} activas<template v-if="countAnuladas > 0">, {{ countAnuladas }} anuladas</template>)</span>
          </span>
        </div>
        <div>
          Total compras activas:
          <strong class="text-sm tabular-nums text-stone-900">{{ formatMoneda(totalActivasMonto) }}</strong>
        </div>
      </div>

      <div class="mt-5">
        <div
          v-if="store.loading && store.items.length === 0"
          data-testid="compras-loading"
          class="space-y-2 py-2"
        >
          <div class="h-10 animate-pulse rounded-lg bg-stone-100" />
          <div class="h-10 animate-pulse rounded-lg bg-stone-100" />
        </div>

        <div
          v-else-if="store.items.length === 0"
          data-testid="compras-empty"
          class="rounded-lg border border-dashed border-stone-200 bg-stone-50 py-10 text-center text-sm text-stone-500"
        >
          No se encontraron compras con los filtros actuales.
        </div>

        <template v-else>
          <!-- Mobile compact cards (B5) -->
          <div
            class="space-y-3 md:hidden"
            :class="store.loading ? 'opacity-60' : 'opacity-100'"
          >
            <div
              v-for="compra in paginatedItems"
              :key="`card-${compra.id}`"
              :data-testid="`compra-card-${compra.id}`"
              class="rounded-xl border border-stone-200 bg-stone-50/70 p-4"
            >
              <div class="flex items-start justify-between gap-2">
                <div>
                  <p class="font-semibold text-stone-900">{{ compra.insumoNombre }}</p>
                  <p class="text-xs text-stone-500">{{ formatFechaHora(compra.fecha) }}</p>
                </div>
                <span
                  class="inline-flex rounded-full px-2.5 py-0.5 text-xs font-medium"
                  :class="
                    compra.estado === 'ACTIVA'
                      ? 'bg-emerald-100 text-emerald-800'
                      : 'bg-red-100 text-red-800'
                  "
                >
                  {{ formatEstadoOperacion(compra.estado) }}
                </span>
              </div>

              <div class="mt-3 grid grid-cols-2 gap-2 text-xs text-stone-600">
                <div>
                  <span class="block text-stone-400">Cantidad</span>
                  <span class="font-semibold tabular-nums text-stone-900">
                    {{ formatCantidad(compra.cantidad) }} {{ compra.unidadMedida }}
                  </span>
                </div>
                <div class="text-right">
                  <span class="block text-stone-400">Costo total</span>
                  <span class="font-semibold tabular-nums text-stone-900">
                    {{ formatMoneda(compra.costoTotal) }}
                  </span>
                </div>
              </div>

              <p
                v-if="compra.estado === 'ANULADA'"
                class="mt-2 text-xs font-medium text-red-700"
              >
                Anulada: {{ compra.motivoAnulacion || 'Sin motivo' }}
              </p>
              <p v-else-if="compra.observacion" class="mt-2 text-xs text-stone-500">
                {{ compra.observacion }}
              </p>

              <div v-if="compra.estado === 'ACTIVA'" class="mt-3 border-t border-stone-200/80 pt-2 text-right">
                <button
                  type="button"
                  class="rounded-md border border-red-300 bg-white px-3 py-1 text-xs font-medium text-red-700 transition hover:bg-red-50"
                  @click="openAnularModal(compra)"
                >
                  Anular
                </button>
              </div>
            </div>
          </div>

          <!-- Desktop table -->
          <div class="hidden overflow-x-auto md:block">
            <table
              data-testid="compras-table"
              class="w-full border-collapse text-left text-sm transition-opacity"
              :class="store.loading ? 'opacity-60' : 'opacity-100'"
            >
              <thead>
                <tr class="border-b border-stone-200 text-xs font-semibold uppercase tracking-wide text-stone-500">
                  <th class="py-3 pr-4">Fecha</th>
                  <th class="px-3 py-3">Insumo</th>
                  <th class="px-3 py-3 text-right">Cantidad</th>
                  <th class="px-3 py-3 text-right">Costo unitario</th>
                  <th class="px-3 py-3 text-right">Costo total</th>
                  <th class="px-3 py-3">Estado</th>
                  <th class="px-3 py-3">Nota / Motivo</th>
                  <th class="py-3 pl-3 text-right">Acciones</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-stone-100">
                <tr
                  v-for="compra in paginatedItems"
                  :key="compra.id"
                  :data-testid="`compra-row-${compra.id}`"
                  class="hover:bg-stone-50"
                >
                  <td class="whitespace-nowrap py-3 pr-4 text-xs text-stone-600">
                    {{ formatFechaHora(compra.fecha) }}
                  </td>
                  <td class="px-3 py-3 font-medium text-stone-900">
                    {{ compra.insumoNombre }}
                  </td>
                  <td class="whitespace-nowrap px-3 py-3 text-right tabular-nums text-stone-900">
                    {{ formatCantidad(compra.cantidad) }} {{ compra.unidadMedida }}
                  </td>
                  <td class="whitespace-nowrap px-3 py-3 text-right tabular-nums text-stone-700">
                    {{ formatMoneda(compra.costoUnitario) }}
                  </td>
                  <td class="whitespace-nowrap px-3 py-3 text-right font-medium tabular-nums text-stone-900">
                    {{ formatMoneda(compra.costoTotal) }}
                  </td>
                  <td class="px-3 py-3">
                    <span
                      :data-testid="`estado-badge-${compra.id}`"
                      class="inline-flex rounded-full px-2.5 py-0.5 text-xs font-medium"
                      :class="
                        compra.estado === 'ACTIVA'
                          ? 'bg-emerald-100 text-emerald-800'
                          : 'bg-red-100 text-red-800'
                      "
                    >
                      {{ formatEstadoOperacion(compra.estado) }}
                    </span>
                  </td>
                  <td class="px-3 py-3 text-xs text-stone-600">
                    <template v-if="compra.estado === 'ANULADA'">
                      <p class="font-medium text-red-700">
                        Anulada: {{ compra.motivoAnulacion || 'Sin motivo' }}
                      </p>
                      <p v-if="compra.observacion" class="text-stone-500">
                        Obs: {{ compra.observacion }}
                      </p>
                    </template>
                    <template v-else>
                      {{ compra.observacion?.trim() || '—' }}
                    </template>
                  </td>
                  <td class="py-3 pl-3 text-right">
                    <button
                      v-if="compra.estado === 'ACTIVA'"
                      type="button"
                      :data-testid="`anular-btn-${compra.id}`"
                      class="rounded-md border border-red-300 bg-white px-2.5 py-1 text-xs font-medium text-red-700 transition hover:bg-red-50"
                      @click="openAnularModal(compra)"
                    >
                      Anular
                    </button>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>

          <div
            v-if="totalPages > 1"
            data-testid="compras-pagination"
            class="mt-4 flex items-center justify-between border-t border-stone-200 pt-3 text-xs text-stone-600"
          >
            <span>Página {{ currentPage }} de {{ totalPages }}</span>
            <div class="flex gap-2">
              <button
                type="button"
                :disabled="currentPage <= 1"
                class="rounded-lg border border-stone-300 bg-white px-3 py-1 font-medium text-stone-700 hover:bg-stone-50 disabled:opacity-50"
                @click="currentPage--"
              >
                Anterior
              </button>
              <button
                type="button"
                :disabled="currentPage >= totalPages"
                class="rounded-lg border border-stone-300 bg-white px-3 py-1 font-medium text-stone-700 hover:bg-stone-50 disabled:opacity-50"
                @click="currentPage++"
              >
                Siguiente
              </button>
            </div>
          </div>
        </template>
      </div>
    </section>

    <div
      v-if="anularModalOpen && compraAAnular"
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
              Anular compra #{{ compraAAnular.id }}
            </h3>
            <p class="mt-1 text-xs text-stone-500">
              Se descontará esta cantidad de tu inventario:
              <span class="tabular-nums">{{ formatCantidad(compraAAnular.cantidad) }}</span>
              {{ compraAAnular.unidadMedida }} de
              <span class="font-medium text-stone-800">{{ compraAAnular.insumoNombre }}</span>.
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
          class="mt-4 rounded-lg border border-red-200 bg-red-50 px-3 py-2 text-xs text-red-700"
        >
          {{ store.error }}
        </p>

        <form class="mt-4 space-y-4" novalidate @submit.prevent="handleAnularSubmit">
          <div>
            <label for="compra-motivo-anulacion" class="block text-xs font-medium text-stone-700">
              Motivo de anulación
            </label>
            <textarea
              id="compra-motivo-anulacion"
              v-model="formMotivoAnulacion"
              rows="3"
              maxlength="255"
              required
              data-testid="input-motivo"
              placeholder="Ej. Error de digitación en cantidad o insumo"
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
