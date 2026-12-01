<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { Download } from 'lucide-vue-next'
import { useToastStore } from '@/stores/toast'
import { downloadCsv } from '@/utils/csv'
import { formatCantidad, formatEstadoOperacion, formatFechaHora, formatMoneda } from '@/utils/formatters'
import { useVentasStore } from '../store'
import {
  CAPACIDADES_BARRIL,
  ESTADOS_VENTA,
  TIPOS_VENTA,
  type CapacidadBarril,
  type EstadoVenta,
  type TipoVenta,
  type Venta,
  type VentaPayload,
  type VentasFilter,
} from '../types'

const store = useVentasStore()
const toastStore = useToastStore()

const formTipoVenta = ref<TipoVenta>('GRANEL')
const formCervezaId = ref<string>('')
const formLitros = ref<string>('')
const formCapacidadBarrilLitros = ref<CapacidadBarril>(CAPACIDADES_BARRIL[0])
const formCantidadBarriles = ref<string>('1')
const formPrecioUnitario = ref<string>('')
const formPrecioTotal = ref<string>('')
const formObservacion = ref<string>('')
const localFormErrors = ref<Record<string, string>>({})

const filterCervezaId = ref<string>('')
const filterTipoVenta = ref<TipoVenta | ''>('')
const filterEstado = ref<EstadoVenta | ''>('')
const filterDesde = ref<string>('')
const filterHasta = ref<string>('')

const anularModalOpen = ref(false)
const ventaAAnular = ref<Venta | null>(null)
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

const selectedBarrilStock = computed(() => {
  const id = Number(formCervezaId.value)
  if (!Number.isFinite(id) || id <= 0) {
    return null
  }
  return (
    store.barrilesStock.find(
      (item) =>
        item.cervezaId === id && item.capacidadLitros === formCapacidadBarrilLitros.value,
    ) ?? null
  )
})

const barrilesDisponibles = computed(() => selectedBarrilStock.value?.cantidadLlenos ?? 0)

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

const litrosEquivalentesBarril = computed(() => {
  if (cantidadBarrilesParsed.value <= 0) {
    return 0
  }
  return formCapacidadBarrilLitros.value * cantidadBarrilesParsed.value
})

const litrosParsed = computed(() => {
  const raw = String(formLitros.value).trim()
  if (!raw) {
    return 0
  }
  const parsed = Number(raw)
  if (!Number.isFinite(parsed) || parsed <= 0) {
    return 0
  }
  return parsed
})

const stockSuficientePreview = computed(() => {
  if (!selectedCerveza.value) {
    return true
  }
  if (formTipoVenta.value === 'GRANEL') {
    if (litrosParsed.value <= 0) {
      return true
    }
    return litrosParsed.value <= selectedCerveza.value.stockLitros
  }
  if (cantidadBarrilesParsed.value <= 0) {
    return true
  }
  return cantidadBarrilesParsed.value <= barrilesDisponibles.value
})

const cervezaFilterOptions = computed(() => {
  const byId = new Map<number, string>()
  for (const cerveza of store.cervezasActivas) {
    byId.set(cerveza.id, cerveza.nombre)
  }
  for (const barril of store.barrilesStock) {
    if (!byId.has(barril.cervezaId)) {
      byId.set(barril.cervezaId, barril.cervezaNombre)
    }
  }
  for (const venta of store.items) {
    if (!byId.has(venta.cervezaId)) {
      byId.set(venta.cervezaId, venta.cervezaNombre)
    }
  }
  return Array.from(byId.entries())
    .map(([id, nombre]) => ({ id, nombre }))
    .sort((a, b) => a.nombre.localeCompare(b.nombre, 'es'))
})

function round2(value: number): number {
  return Math.round((value + Number.EPSILON) * 100) / 100
}

function formatTipoVentaLabel(tipo: TipoVenta): string {
  return tipo === 'GRANEL' ? 'Por litros' : 'Por barriles'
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

function getCantidadCalculo(): number {
  const raw =
    formTipoVenta.value === 'GRANEL'
      ? String(formLitros.value).trim()
      : String(formCantidadBarriles.value).trim()
  if (!raw) {
    return Number.NaN
  }
  return Number(raw)
}

function recalculateTotalFromUnitario(): void {
  const qty = getCantidadCalculo()
  const unitRaw = String(formPrecioUnitario.value).trim()
  const unit = unitRaw === '' ? Number.NaN : Number(unitRaw)
  if (Number.isFinite(qty) && qty > 0 && Number.isFinite(unit) && unit >= 0) {
    formPrecioTotal.value = String(round2(qty * unit))
  }
}

function handlePrecioUnitarioInput(): void {
  recalculateTotalFromUnitario()
}

function handlePrecioTotalInput(): void {
  const qty = getCantidadCalculo()
  const totalRaw = String(formPrecioTotal.value).trim()
  const total = totalRaw === '' ? Number.NaN : Number(totalRaw)
  if (Number.isFinite(qty) && qty > 0 && Number.isFinite(total) && total >= 0) {
    formPrecioUnitario.value = String(round2(total / qty))
  }
}

function handleCantidadChange(): void {
  recalculateTotalFromUnitario()
}

function handleTipoVentaChange(nextTipo: TipoVenta): void {
  if (formTipoVenta.value === nextTipo) {
    return
  }
  formTipoVenta.value = nextTipo
  localFormErrors.value = {}
  if (errorScope.value === 'create') {
    store.clearErrors()
  }
  recalculateTotalFromUnitario()
}

function validateCreateForm(): boolean {
  const errors: Record<string, string> = {}

  const cervezaId = Number(formCervezaId.value)
  if (!formCervezaId.value || !Number.isFinite(cervezaId) || cervezaId <= 0) {
    errors.cervezaId = 'Selecciona una cerveza activa.'
  }

  if (formTipoVenta.value === 'GRANEL') {
    const rawLitros = String(formLitros.value).trim()
    const litros = rawLitros === '' ? Number.NaN : Number(rawLitros)
    if (!Number.isFinite(litros) || litros <= 0) {
      errors.litros = 'Los litros deben ser mayores que 0.'
    }
  } else {
    if (!CAPACIDADES_BARRIL.includes(formCapacidadBarrilLitros.value)) {
      errors.capacidadBarrilLitros = 'Selecciona una capacidad válida (20 L, 30 L o 50 L).'
    }
    const rawQty = String(formCantidadBarriles.value).trim()
    const qty = rawQty === '' ? Number.NaN : Number(rawQty)
    if (!Number.isInteger(qty) || qty < 1) {
      errors.cantidadBarriles = 'La cantidad de barriles debe ser un entero mayor o igual a 1.'
    }
  }

  const rawUnit = String(formPrecioUnitario.value).trim()
  const precioUnitario = rawUnit === '' ? Number.NaN : Number(rawUnit)
  if (!Number.isFinite(precioUnitario) || precioUnitario < 0) {
    errors.precioUnitario = 'El precio unitario debe ser mayor o igual a 0.'
  }

  const rawTotal = String(formPrecioTotal.value).trim()
  const precioTotal = rawTotal === '' ? Number.NaN : Number(rawTotal)
  if (!Number.isFinite(precioTotal) || precioTotal < 0) {
    errors.precioTotal = 'El precio total debe ser mayor o igual a 0.'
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
  formLitros.value = ''
  formCapacidadBarrilLitros.value = CAPACIDADES_BARRIL[0]
  formCantidadBarriles.value = '1'
  formPrecioUnitario.value = ''
  formPrecioTotal.value = ''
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
  const precioUnitario = round2(Number(String(formPrecioUnitario.value).trim()))
  const precioTotal = round2(Number(String(formPrecioTotal.value).trim()))

  const payload: VentaPayload =
    formTipoVenta.value === 'GRANEL'
      ? {
          cervezaId: Number(formCervezaId.value),
          tipoVenta: 'GRANEL',
          litros: Number(String(formLitros.value).trim()),
          precioUnitario,
          precioTotal,
          observacion: obs ? obs : null,
        }
      : {
          cervezaId: Number(formCervezaId.value),
          tipoVenta: 'BARRIL',
          capacidadBarrilLitros: formCapacidadBarrilLitros.value,
          cantidadBarriles: Number(String(formCantidadBarriles.value).trim()),
          precioUnitario,
          precioTotal,
          observacion: obs ? obs : null,
        }

  const created = await store.registrarVenta(payload)
  if (created) {
    resetCreateForm()
    errorScope.value = 'page'
    const message =
      created.tipoVenta === 'GRANEL'
        ? `Venta #${created.id} registrada: ${formatCantidad(created.litros)} L a granel de ${created.cervezaNombre} (${formatMoneda(created.precioTotal)}).`
        : `Venta #${created.id} registrada: ${created.cantidadBarriles} barril(es) de ${created.capacidadBarrilLitros} L de ${created.cervezaNombre} (${formatMoneda(created.precioTotal)}).`
    toastStore.success(message)
  }
}

function buildFilterPayload(): VentasFilter {
  const next: VentasFilter = {}

  if (filterCervezaId.value !== '') {
    const parsed = Number(filterCervezaId.value)
    if (Number.isFinite(parsed) && parsed > 0) {
      next.cervezaId = parsed
    }
  }

  if (filterTipoVenta.value) {
    next.tipoVenta = filterTipoVenta.value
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
  void store.fetchVentas(buildFilterPayload())
}

function handleClearFilters(): void {
  filterCervezaId.value = ''
  filterTipoVenta.value = ''
  filterEstado.value = ''
  filterDesde.value = ''
  filterHasta.value = ''
  errorScope.value = 'page'
  void store.resetFilters()
}

function openAnularModal(venta: Venta): void {
  store.clearErrors()
  localAnularErrors.value = {}
  formMotivoAnulacion.value = ''
  ventaAAnular.value = venta
  errorScope.value = 'anular'
  anularModalOpen.value = true
}

function closeAnularModal(): void {
  anularModalOpen.value = false
  ventaAAnular.value = null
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
  if (!ventaAAnular.value) {
    return
  }

  errorScope.value = 'anular'
  store.clearErrors()

  if (!validateAnularForm()) {
    return
  }

  const ventaId = ventaAAnular.value.id
  const updated = await store.anularVenta(ventaId, {
    motivo: formMotivoAnulacion.value.trim(),
  })

  if (updated) {
    closeAnularModal()
    toastStore.success(`Venta #${ventaId} anulada correctamente.`)
  }
}

const pageSize = 20
const currentPage = ref(1)

const ventasActivas = computed(() => store.items.filter((v) => v.estado === 'ACTIVA'))
const countActivas = computed(() => ventasActivas.value.length)
const countAnuladas = computed(() => store.items.length - countActivas.value)
const totalVendidoMonto = computed(() =>
  ventasActivas.value.reduce((acc, v) => acc + v.precioTotal, 0),
)
const totalLitrosVendidos = computed(() =>
  ventasActivas.value.reduce((acc, v) => acc + v.litros, 0),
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
    'murken-ventas.csv',
    [
      'ID',
      'Fecha',
      'Cerveza',
      'Formato',
      'Litros',
      'Barriles',
      'Capacidad barril (L)',
      'Precio unitario',
      'Total',
      'Estado',
      'Observación',
      'Motivo anulación',
    ],
    store.items.map((v) => [
      v.id,
      formatFechaHora(v.fecha),
      v.cervezaNombre,
      v.tipoVenta === 'GRANEL' ? 'Por litros' : `Barril ${v.capacidadBarrilLitros} L`,
      v.litros,
      v.cantidadBarriles ?? '',
      v.capacidadBarrilLitros ?? '',
      v.precioUnitario,
      v.precioTotal,
      formatEstadoOperacion(v.estado),
      v.observacion?.trim() || '',
      v.motivoAnulacion?.trim() || '',
    ]),
  )
}

onMounted(() => {
  errorScope.value = 'page'
  void Promise.all([store.fetchCatalogos(), store.fetchVentas()])
})
</script>

<template>
  <div class="grid grid-cols-1 items-start gap-6 xl:grid-cols-12">
    <section class="rounded-xl border border-stone-200 bg-white p-6 shadow-xs xl:sticky xl:top-20 xl:col-span-4">
      <div class="space-y-3">
        <div>
          <h2 class="text-lg font-semibold text-stone-900">Nueva venta</h2>
          <p class="text-sm text-stone-500">
            Registra ventas por litros o por barriles.
          </p>
        </div>

        <div
          role="group"
          aria-label="Formato de venta"
          class="inline-flex w-full rounded-lg border border-stone-200 bg-stone-100 p-1"
        >
          <button
            type="button"
            data-testid="mode-granel"
            :aria-pressed="formTipoVenta === 'GRANEL'"
            class="flex-1 rounded-md px-3 py-1.5 text-xs font-medium transition"
            :class="
              formTipoVenta === 'GRANEL'
                ? 'bg-amber-600 text-white shadow-xs'
                : 'text-stone-700 hover:text-stone-900'
            "
            @click="handleTipoVentaChange('GRANEL')"
          >
            Por litros
          </button>
          <button
            type="button"
            data-testid="mode-barril"
            :aria-pressed="formTipoVenta === 'BARRIL'"
            class="flex-1 rounded-md px-3 py-1.5 text-xs font-medium transition"
            :class="
              formTipoVenta === 'BARRIL'
                ? 'bg-amber-600 text-white shadow-xs'
                : 'text-stone-700 hover:text-stone-900'
            "
            @click="handleTipoVentaChange('BARRIL')"
          >
            Por barriles (20 / 30 / 50 L)
          </button>
        </div>
      </div>

      <p
        v-if="errorScope === 'create' && store.error"
        data-testid="form-error"
        role="alert"
        class="mt-4 rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700"
      >
        {{ store.error }}
      </p>

      <form class="mt-5 space-y-4" novalidate @submit.prevent="handleCreateSubmit">
        <div class="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <div class="sm:col-span-2">
            <label for="venta-cerveza" class="block text-xs font-medium text-stone-700">
              Cerveza
            </label>
            <select
              id="venta-cerveza"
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

          <template v-if="formTipoVenta === 'GRANEL'">
            <div class="sm:col-span-2">
              <label for="venta-litros" class="block text-xs font-medium text-stone-700">
                Litros
              </label>
              <input
                id="venta-litros"
                v-model="formLitros"
                type="number"
                min="0.001"
                step="0.001"
                data-testid="input-litros"
                placeholder="0"
                class="mt-1 w-full rounded-lg border border-stone-300 px-3 py-2 text-sm tabular-nums text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
                @input="handleCantidadChange"
              />
              <p
                v-if="getCreateFieldError('litros')"
                data-testid="error-litros"
                class="mt-1 text-xs text-red-600"
              >
                {{ getCreateFieldError('litros') }}
              </p>
            </div>
          </template>

          <template v-else>
            <div>
              <label for="venta-capacidad" class="block text-xs font-medium text-stone-700">
                Tamaño del barril
              </label>
              <select
                id="venta-capacidad"
                v-model.number="formCapacidadBarrilLitros"
                data-testid="select-capacidad"
                class="mt-1 w-full rounded-lg border border-stone-300 bg-white px-3 py-2 text-sm text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
              >
                <option v-for="capacidad in CAPACIDADES_BARRIL" :key="capacidad" :value="capacidad">
                  {{ capacidad }} L
                </option>
              </select>
              <p
                v-if="getCreateFieldError('capacidadBarrilLitros')"
                data-testid="error-capacidadBarrilLitros"
                class="mt-1 text-xs text-red-600"
              >
                {{ getCreateFieldError('capacidadBarrilLitros') }}
              </p>
            </div>

            <div>
              <label for="venta-cantidad-barriles" class="block text-xs font-medium text-stone-700">
                Cantidad de barriles
              </label>
              <input
                id="venta-cantidad-barriles"
                v-model="formCantidadBarriles"
                type="number"
                min="1"
                step="1"
                data-testid="input-cantidad-barriles"
                placeholder="1"
                class="mt-1 w-full rounded-lg border border-stone-300 px-3 py-2 text-sm tabular-nums text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
                @input="handleCantidadChange"
              />
              <p
                v-if="getCreateFieldError('cantidadBarriles')"
                data-testid="error-cantidadBarriles"
                class="mt-1 text-xs text-red-600"
              >
                {{ getCreateFieldError('cantidadBarriles') }}
              </p>
            </div>
          </template>

          <div>
            <label for="venta-precio-unitario" class="block text-xs font-medium text-stone-700">
              {{
                formTipoVenta === 'GRANEL'
                  ? 'Precio por litro ($)'
                  : 'Precio por barril ($)'
              }}
            </label>
            <input
              id="venta-precio-unitario"
              v-model="formPrecioUnitario"
              type="number"
              min="0"
              step="0.01"
              data-testid="input-precio-unitario"
              placeholder="0"
              class="mt-1 w-full rounded-lg border border-stone-300 px-3 py-2 text-sm tabular-nums text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
              @input="handlePrecioUnitarioInput"
            />
            <p
              v-if="getCreateFieldError('precioUnitario')"
              data-testid="error-precioUnitario"
              class="mt-1 text-xs text-red-600"
            >
              {{ getCreateFieldError('precioUnitario') }}
            </p>
          </div>

          <div>
            <label for="venta-precio-total" class="block text-xs font-medium text-stone-700">
              Total ($)
            </label>
            <input
              id="venta-precio-total"
              v-model="formPrecioTotal"
              type="number"
              min="0"
              step="0.01"
              data-testid="input-precio-total"
              placeholder="0"
              class="mt-1 w-full rounded-lg border border-stone-300 px-3 py-2 text-sm tabular-nums text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
              @input="handlePrecioTotalInput"
            />
            <p
              v-if="getCreateFieldError('precioTotal')"
              data-testid="error-precioTotal"
              class="mt-1 text-xs text-red-600"
            >
              {{ getCreateFieldError('precioTotal') }}
            </p>
          </div>

          <div class="sm:col-span-2">
            <label for="venta-observacion" class="block text-xs font-medium text-stone-700">
              Nota (opcional)
            </label>
            <input
              id="venta-observacion"
              v-model="formObservacion"
              type="text"
              maxlength="255"
              data-testid="input-observacion"
              placeholder="Ej. Venta directa o despacho programado"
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
          data-testid="disponibilidad-panel"
          class="flex flex-wrap items-center justify-between gap-4 rounded-lg border border-stone-200 bg-stone-50 px-4 py-3 text-sm"
        >
          <div v-if="formTipoVenta === 'GRANEL'" class="flex flex-wrap items-center gap-6">
            <div>
              <span class="text-xs font-medium text-stone-500">Disponible</span>
              <p data-testid="disponible-granel" class="font-semibold tabular-nums text-stone-900">
                {{ selectedCerveza ? `${formatCantidad(selectedCerveza.stockLitros)} L` : '—' }}
              </p>
            </div>
            <div>
              <span class="text-xs font-medium text-stone-500">A vender</span>
              <p data-testid="solicitado-granel" class="font-semibold tabular-nums text-stone-900">
                {{ formatCantidad(litrosParsed) }} L
              </p>
            </div>
          </div>

          <div v-else class="flex flex-wrap items-center gap-6">
            <div>
              <span class="text-xs font-medium text-stone-500">
                Disponible ({{ formCapacidadBarrilLitros }} L)
              </span>
              <p data-testid="disponible-barriles" class="font-semibold tabular-nums text-stone-900">
                {{ selectedCerveza ? `${barrilesDisponibles} barril(es)` : '—' }}
              </p>
            </div>
            <div>
              <span class="text-xs font-medium text-stone-500">Total litros</span>
              <p data-testid="litros-equivalentes" class="font-semibold tabular-nums text-stone-900">
                {{ formatCantidad(litrosEquivalentesBarril) }} L
              </p>
            </div>
          </div>

          <span
            v-if="
              selectedCerveza &&
              ((formTipoVenta === 'GRANEL' && litrosParsed > 0) ||
                (formTipoVenta === 'BARRIL' && cantidadBarrilesParsed > 0))
            "
            data-testid="stock-estado-badge"
            class="inline-flex rounded-full px-2.5 py-1 text-xs font-medium"
            :class="
              stockSuficientePreview
                ? 'bg-emerald-100 text-emerald-800'
                : 'bg-red-100 text-red-800'
            "
          >
            {{
              stockSuficientePreview
                ? 'Alcanza'
                : formTipoVenta === 'GRANEL'
                  ? `No alcanza (faltan ${formatCantidad(litrosParsed - selectedCerveza.stockLitros)} L)`
                  : `No alcanza (faltan ${cantidadBarrilesParsed - barrilesDisponibles} barril(es))`
            }}
          </span>
        </div>

        <div class="flex items-center justify-end pt-1">
          <button
            type="submit"
            data-testid="submit-venta-btn"
            :disabled="store.saving"
            class="w-full rounded-lg bg-amber-600 px-4 py-2 text-sm font-medium text-white transition hover:bg-amber-700 disabled:cursor-not-allowed disabled:opacity-60 sm:w-auto"
          >
            {{ store.saving ? 'Registrando...' : 'Registrar venta' }}
          </button>
        </div>
      </form>
    </section>

    <section class="rounded-xl border border-stone-200 bg-white p-6 shadow-xs xl:col-span-8">
      <div class="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h2 class="text-lg font-semibold text-stone-900">Historial de ventas</h2>
          <p class="text-sm text-stone-500">
            Ventas realizadas y anuladas.
          </p>
        </div>
        <button
          type="button"
          data-testid="export-ventas-csv"
          :disabled="store.items.length === 0"
          class="inline-flex items-center gap-2 rounded-lg border border-stone-300 bg-white px-3.5 py-2 text-xs font-semibold text-stone-700 transition-colors hover:bg-stone-50 disabled:cursor-not-allowed disabled:opacity-50"
          @click="handleExportCsv"
        >
          <Download class="h-4 w-4" />
          Exportar CSV
        </button>
      </div>

      <div
        class="mt-5 grid grid-cols-1 gap-3 rounded-lg border border-stone-200 bg-stone-50 p-4 sm:grid-cols-2 lg:grid-cols-6"
        aria-label="Filtros de ventas"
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
            @change="handleFilterChange"
          >
            <option value="">Todas</option>
            <option v-for="c in cervezaFilterOptions" :key="c.id" :value="String(c.id)">
              {{ c.nombre }}
            </option>
          </select>
        </div>

        <div>
          <label for="filter-tipo" class="block text-xs font-medium text-stone-700">
            Formato
          </label>
          <select
            id="filter-tipo"
            v-model="filterTipoVenta"
            data-testid="filter-tipo"
            class="mt-1 w-full rounded-lg border border-stone-300 bg-white px-3 py-2 text-sm text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
            @change="handleFilterChange"
          >
            <option value="">Todos</option>
            <option v-for="tipo in TIPOS_VENTA" :key="tipo" :value="tipo">
              {{ formatTipoVentaLabel(tipo) }}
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
            <option v-for="estado in ESTADOS_VENTA" :key="estado" :value="estado">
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
        role="alert"
        class="mt-4 rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700"
      >
        {{ store.error }}
      </p>

      <!-- Summary bar (A3) -->
      <div
        v-if="store.items.length > 0"
        data-testid="ventas-summary"
        class="mt-4 flex flex-wrap items-center justify-between gap-3 rounded-lg border border-stone-200 bg-stone-50/70 px-4 py-2.5 text-xs text-stone-700"
      >
        <div class="flex flex-wrap items-center gap-4">
          <span>
            Registros:
            <strong class="tabular-nums text-stone-900">{{ store.items.length }}</strong>
            <span class="text-stone-500">({{ countActivas }} activas<template v-if="countAnuladas > 0">, {{ countAnuladas }} anuladas</template>)</span>
          </span>
          <span>
            Litros activos:
            <strong class="tabular-nums text-stone-900">{{ formatCantidad(totalLitrosVendidos) }} L</strong>
          </span>
        </div>
        <div>
          Total ventas activas:
          <strong class="text-sm tabular-nums text-stone-900">{{ formatMoneda(totalVendidoMonto) }}</strong>
        </div>
      </div>

      <div class="mt-5">
        <div
          v-if="store.loading && store.items.length === 0"
          data-testid="ventas-loading"
          class="space-y-2 py-2"
        >
          <div class="h-10 animate-pulse rounded-lg bg-stone-100" />
          <div class="h-10 animate-pulse rounded-lg bg-stone-100" />
        </div>

        <div
          v-else-if="store.items.length === 0"
          data-testid="ventas-empty"
          class="rounded-lg border border-dashed border-stone-200 bg-stone-50 py-10 text-center text-sm text-stone-500"
        >
          No se encontraron ventas con los filtros actuales.
        </div>

        <template v-else>
          <!-- Mobile compact cards (B5) -->
          <div
            class="space-y-3 md:hidden"
            :class="store.loading ? 'opacity-60' : 'opacity-100'"
          >
            <div
              v-for="venta in paginatedItems"
              :key="`card-${venta.id}`"
              :data-testid="`venta-card-${venta.id}`"
              class="rounded-xl border border-stone-200 bg-stone-50/70 p-4"
            >
              <div class="flex items-start justify-between gap-2">
                <div>
                  <p class="font-semibold text-stone-900">{{ venta.cervezaNombre }}</p>
                  <p class="text-xs text-stone-500">{{ formatFechaHora(venta.fecha) }}</p>
                </div>
                <span
                  class="inline-flex rounded-full px-2.5 py-0.5 text-xs font-medium"
                  :class="
                    venta.estado === 'ACTIVA'
                      ? 'bg-emerald-100 text-emerald-800'
                      : 'bg-red-100 text-red-800'
                  "
                >
                  {{ formatEstadoOperacion(venta.estado) }}
                </span>
              </div>

              <div class="mt-3 grid grid-cols-2 gap-2 text-xs text-stone-600">
                <div>
                  <span class="block text-stone-400">Formato</span>
                  <span class="font-medium text-stone-800">
                    <template v-if="venta.tipoVenta === 'GRANEL'">
                      {{ formatCantidad(venta.litros) }} L (a granel)
                    </template>
                    <template v-else>
                      {{ venta.cantidadBarriles }} barril(es) {{ venta.capacidadBarrilLitros }} L · {{ formatCantidad(venta.litros) }} L
                    </template>
                  </span>
                </div>
                <div class="text-right">
                  <span class="block text-stone-400">Total</span>
                  <span class="font-semibold tabular-nums text-stone-900">
                    {{ formatMoneda(venta.precioTotal) }}
                  </span>
                </div>
              </div>

              <p
                v-if="venta.estado === 'ANULADA'"
                class="mt-2 text-xs font-medium text-red-700"
              >
                Anulada: {{ venta.motivoAnulacion || 'Sin motivo' }}
              </p>
              <p v-else-if="venta.observacion" class="mt-2 text-xs text-stone-500">
                {{ venta.observacion }}
              </p>

              <div v-if="venta.estado === 'ACTIVA'" class="mt-3 border-t border-stone-200/80 pt-2 text-right">
                <button
                  type="button"
                  class="rounded-md border border-red-300 bg-white px-3 py-1 text-xs font-medium text-red-700 transition hover:bg-red-50"
                  @click="openAnularModal(venta)"
                >
                  Anular
                </button>
              </div>
            </div>
          </div>

          <!-- Desktop table -->
          <div class="hidden overflow-x-auto md:block">
            <table
              data-testid="ventas-table"
              class="w-full border-collapse text-left text-sm transition-opacity"
              :class="store.loading ? 'opacity-60' : 'opacity-100'"
            >
              <thead>
                <tr class="border-b border-stone-200 text-xs font-semibold uppercase tracking-wide text-stone-500">
                  <th class="py-3 pr-4">Fecha</th>
                  <th class="px-3 py-3">Cerveza</th>
                  <th class="px-3 py-3">Formato</th>
                  <th class="px-3 py-3 text-right">Detalle</th>
                  <th class="px-3 py-3 text-right">Precio unitario</th>
                  <th class="px-3 py-3 text-right">Total</th>
                  <th class="px-3 py-3">Estado</th>
                  <th class="px-3 py-3">Nota / Motivo</th>
                  <th class="py-3 pl-3 text-right">Acciones</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-stone-100">
                <tr
                  v-for="venta in paginatedItems"
                  :key="venta.id"
                  :data-testid="`venta-row-${venta.id}`"
                  class="hover:bg-stone-50"
                >
                  <td class="whitespace-nowrap py-3 pr-4 text-xs text-stone-600">
                    {{ formatFechaHora(venta.fecha) }}
                  </td>
                  <td class="px-3 py-3 font-medium text-stone-900">
                    {{ venta.cervezaNombre }}
                  </td>
                  <td class="whitespace-nowrap px-3 py-3">
                    <span
                      class="inline-flex rounded-full px-2.5 py-0.5 text-xs font-medium"
                      :class="
                        venta.tipoVenta === 'GRANEL'
                          ? 'bg-stone-100 text-stone-800'
                          : 'bg-amber-100 text-amber-800'
                      "
                    >
                      {{
                        venta.tipoVenta === 'GRANEL'
                          ? 'Por litros'
                          : `Barril ${venta.capacidadBarrilLitros} L`
                      }}
                    </span>
                  </td>
                  <td class="whitespace-nowrap px-3 py-3 text-right tabular-nums text-stone-900">
                    <template v-if="venta.tipoVenta === 'GRANEL'">
                      {{ formatCantidad(venta.litros) }} L
                    </template>
                    <template v-else>
                      {{ venta.cantidadBarriles }} barril(es) · {{ formatCantidad(venta.litros) }} L
                    </template>
                  </td>
                  <td class="whitespace-nowrap px-3 py-3 text-right tabular-nums text-stone-700">
                    {{ formatMoneda(venta.precioUnitario) }}
                  </td>
                  <td class="whitespace-nowrap px-3 py-3 text-right font-medium tabular-nums text-stone-900">
                    {{ formatMoneda(venta.precioTotal) }}
                  </td>
                  <td class="px-3 py-3">
                    <span
                      :data-testid="`estado-badge-${venta.id}`"
                      class="inline-flex rounded-full px-2.5 py-0.5 text-xs font-medium"
                      :class="
                        venta.estado === 'ACTIVA'
                          ? 'bg-emerald-100 text-emerald-800'
                          : 'bg-red-100 text-red-800'
                      "
                    >
                      {{ formatEstadoOperacion(venta.estado) }}
                    </span>
                  </td>
                  <td class="px-3 py-3 text-xs text-stone-600">
                    <template v-if="venta.estado === 'ANULADA'">
                      <p class="font-medium text-red-700">
                        Anulada: {{ venta.motivoAnulacion || 'Sin motivo' }}
                      </p>
                      <p v-if="venta.observacion" class="text-stone-500">
                        Obs: {{ venta.observacion }}
                      </p>
                    </template>
                    <template v-else>
                      {{ venta.observacion?.trim() || '—' }}
                    </template>
                  </td>
                  <td class="py-3 pl-3 text-right">
                    <button
                      v-if="venta.estado === 'ACTIVA'"
                      type="button"
                      :data-testid="`anular-btn-${venta.id}`"
                      class="rounded-md border border-red-300 bg-white px-2.5 py-1 text-xs font-medium text-red-700 transition hover:bg-red-50"
                      @click="openAnularModal(venta)"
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
            data-testid="ventas-pagination"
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
      v-if="anularModalOpen && ventaAAnular"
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
              Anular venta #{{ ventaAAnular.id }}
            </h3>
            <p class="mt-1 text-xs text-stone-500">
              Se repondrá esta venta en tu inventario:
              <span class="font-medium text-stone-800">{{ ventaAAnular.cervezaNombre }}</span>
              (<template v-if="ventaAAnular.tipoVenta === 'GRANEL'"
                ><span class="tabular-nums">{{ formatCantidad(ventaAAnular.litros) }} L</span> a granel</template
              ><template v-else
                >{{ ventaAAnular.cantidadBarriles }} barril(es) de
                {{ ventaAAnular.capacidadBarrilLitros }} L</template
              >).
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
            <label for="venta-motivo-anulacion" class="block text-xs font-medium text-stone-700">
              Motivo de anulación
            </label>
            <textarea
              id="venta-motivo-anulacion"
              v-model="formMotivoAnulacion"
              rows="3"
              maxlength="255"
              required
              data-testid="input-motivo"
              placeholder="Ej. Error de digitación en cantidad o modalidad"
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
