<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { AlertTriangle, BookOpen, FlaskConical, ShoppingCart } from 'lucide-vue-next'
import { useToastStore } from '@/stores/toast'
import { formatCantidad, formatFechaHora } from '@/utils/formatters'
import { useProduccionStore } from '../store'
import type { Produccion, ProduccionesFilter } from '../types'

const route = useRoute()
const store = useProduccionStore()
const toastStore = useToastStore()

const observacion = ref('')
const localObservacionError = ref<string | null>(null)
const confirmarModalOpen = ref(false)

const filterRecetaId = ref('')
const filterCervezaId = ref('')
const filterDesde = ref('')
const filterHasta = ref('')

const selectedRecetaValue = computed(() =>
  store.recetaSeleccionadaId === null ? '' : String(store.recetaSeleccionadaId),
)

const selectedRecetaOption = computed(() => {
  if (store.recetaSeleccionadaId === null) {
    return null
  }
  return store.recetasActivas.find((receta) => receta.id === store.recetaSeleccionadaId) ?? null
})

const recetaFilterOptions = computed(() => {
  const byId = new Map<number, string>()
  for (const receta of store.recetasActivas) {
    byId.set(receta.id, receta.nombre)
  }
  for (const prod of store.historial) {
    if (!byId.has(prod.recetaId)) {
      byId.set(prod.recetaId, prod.recetaNombre)
    }
  }
  return Array.from(byId.entries())
    .map(([id, nombre]) => ({ id, nombre }))
    .sort((a, b) => a.nombre.localeCompare(b.nombre, 'es'))
})

const cervezaFilterOptions = computed(() => {
  const byId = new Map<number, string>()
  for (const receta of store.recetasActivas) {
    byId.set(receta.cervezaId, receta.cervezaNombre)
  }
  for (const prod of store.historial) {
    if (!byId.has(prod.cervezaId)) {
      byId.set(prod.cervezaId, prod.cervezaNombre)
    }
  }
  return Array.from(byId.entries())
    .map(([id, nombre]) => ({ id, nombre }))
    .sort((a, b) => a.nombre.localeCompare(b.nombre, 'es'))
})

function getStockResultante(produccion: Produccion): number | null {
  const raw =
    produccion.stockCervezaResultante ??
    produccion.stockResultanteCerveza ??
    produccion.stockResultante
  if (raw === undefined || raw === null) {
    return null
  }
  const numeric = Number(raw)
  return Number.isFinite(numeric) ? numeric : null
}

function parseRouteRecetaId(): number | null {
  const raw = Array.isArray(route.query.recetaId)
    ? route.query.recetaId[0]
    : route.query.recetaId
  if (!raw) {
    return null
  }
  const parsed = Number(raw)
  return Number.isInteger(parsed) && parsed > 0 ? parsed : null
}

function handleRecetaChange(event: Event): void {
  const value = (event.target as HTMLSelectElement).value
  localObservacionError.value = null
  if (!value) {
    void store.seleccionarReceta(null)
    return
  }
  const parsed = Number(value)
  void store.seleccionarReceta(Number.isFinite(parsed) && parsed > 0 ? parsed : null)
}

function handlePrepararSubmit(): void {
  if (store.recetaSeleccionadaId === null || store.preparando) {
    return
  }

  localObservacionError.value = null
  const trimmedObs = observacion.value.trim()
  if (trimmedObs.length > 255) {
    localObservacionError.value = 'La observación no puede superar los 255 caracteres.'
    return
  }

  confirmarModalOpen.value = true
}

function closeConfirmarModal(): void {
  if (store.preparando) {
    return
  }
  confirmarModalOpen.value = false
}

async function handleConfirmarPreparar(): Promise<void> {
  if (store.recetaSeleccionadaId === null || store.preparando) {
    return
  }

  const trimmedObs = observacion.value.trim()
  const created = await store.preparar(
    store.recetaSeleccionadaId,
    trimmedObs ? trimmedObs : null,
  )
  confirmarModalOpen.value = false
  if (created) {
    observacion.value = ''
    toastStore.success(
      `Producción #${created.id} preparada: +${formatCantidad(created.litrosProducidos)} L de ${created.cervezaNombre}.`,
    )
  }
}

function buildFilterPayload(): ProduccionesFilter {
  const next: ProduccionesFilter = {}

  if (filterRecetaId.value !== '') {
    const parsed = Number(filterRecetaId.value)
    if (Number.isFinite(parsed) && parsed > 0) {
      next.recetaId = parsed
    }
  }

  if (filterCervezaId.value !== '') {
    const parsed = Number(filterCervezaId.value)
    if (Number.isFinite(parsed) && parsed > 0) {
      next.cervezaId = parsed
    }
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
  void store.fetchHistorial(buildFilterPayload())
}

function handleClearFilters(): void {
  filterRecetaId.value = ''
  filterCervezaId.value = ''
  filterDesde.value = ''
  filterHasta.value = ''
  void store.resetFilters()
}

onMounted(async () => {
  const routeRecetaId = parseRouteRecetaId()
  await Promise.all([store.fetchRecetasActivas(), store.fetchHistorial()])
  if (routeRecetaId !== null) {
    await store.seleccionarReceta(routeRecetaId)
  }
})
</script>

<template>
  <div class="space-y-6">
    <section class="rounded-xl border border-stone-200 bg-white p-6 shadow-xs">
      <div class="flex flex-wrap items-start justify-between gap-4">
        <div>
          <h2 class="text-lg font-semibold text-stone-900">Preparar cerveza</h2>
          <p class="text-sm text-stone-500">
            Elige una receta, revisa que alcancen los ingredientes y confirma la preparación.
          </p>
        </div>

        <div
          v-if="selectedRecetaOption"
          class="rounded-lg border border-amber-200 bg-amber-50 px-3 py-1.5 text-xs font-medium text-amber-900"
        >
          Rinde:
          <span class="font-semibold tabular-nums">
            {{ formatCantidad(selectedRecetaOption.litrosRendimiento) }} L
          </span>
        </div>
      </div>

      <div
        v-if="store.ultimaProduccion"
        data-testid="produccion-success"
        role="status"
        class="mt-4 rounded-lg border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-900"
      >
        <p class="font-medium">
          Preparación #{{ store.ultimaProduccion.id }} lista:
          <span class="font-semibold">{{ store.ultimaProduccion.recetaNombre }}</span>
          ({{ store.ultimaProduccion.cervezaNombre }}).
        </p>
        <p class="mt-1 text-xs text-emerald-800">
          Litros preparados:
          <span class="font-semibold tabular-nums">{{ formatCantidad(store.ultimaProduccion.litrosProducidos) }} L</span>
          <template v-if="getStockResultante(store.ultimaProduccion) !== null">
            · Disponible a granel:
            <span class="font-semibold tabular-nums">
              {{ formatCantidad(getStockResultante(store.ultimaProduccion)!) }} L
            </span>
          </template>
        </p>
      </div>

      <p
        v-if="store.error && store.faltantes.length === 0"
        data-testid="produccion-error"
        role="alert"
        class="mt-4 rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700"
      >
        {{ store.error }}
      </p>

      <div
        v-if="store.faltantes.length > 0"
        data-testid="faltantes-alert"
        role="alert"
        class="mt-4 rounded-xl border border-red-300 bg-red-50 p-4"
      >
        <div class="flex flex-wrap items-start justify-between gap-2">
          <div>
            <h3 class="text-sm font-semibold text-red-900">
              No se puede preparar porque faltan ingredientes
            </h3>
            <p class="mt-0.5 text-xs text-red-800">
              {{ store.error || 'No se descontó ningún ingrediente ni se modificó el inventario.' }}
            </p>
          </div>
          <span class="rounded-full bg-red-100 px-2.5 py-0.5 text-xs font-semibold tabular-nums text-red-800">
            {{ store.faltantes.length }} faltante(s)
          </span>
        </div>

        <div class="mt-3 overflow-x-auto rounded-lg border border-red-200 bg-white">
          <table data-testid="tabla-faltantes" class="w-full border-collapse text-left text-sm">
            <thead>
              <tr class="border-b border-red-200 bg-red-50/70 text-xs font-semibold uppercase tracking-wide text-red-900">
                <th class="px-3 py-2.5">Insumo</th>
                <th class="px-3 py-2.5">Unidad</th>
                <th class="px-3 py-2.5 text-right">Requerido</th>
                <th class="px-3 py-2.5 text-right">Disponible</th>
                <th class="px-3 py-2.5 text-right">Faltante</th>
                <th class="px-3 py-2.5 text-right">Acción</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-red-100">
              <tr
                v-for="item in store.faltantes"
                :key="item.insumoId"
                :data-testid="`faltante-row-${item.insumoId}`"
                class="hover:bg-red-50/40"
              >
                <td class="px-3 py-2.5 font-medium text-stone-900">
                  {{ item.nombre }}
                </td>
                <td class="px-3 py-2.5 text-xs text-stone-600">
                  {{ item.unidadMedida }}
                </td>
                <td class="whitespace-nowrap px-3 py-2.5 text-right tabular-nums text-stone-800">
                  {{ formatCantidad(item.requerido) }} {{ item.unidadMedida }}
                </td>
                <td class="whitespace-nowrap px-3 py-2.5 text-right tabular-nums text-stone-700">
                  {{ formatCantidad(item.disponible) }} {{ item.unidadMedida }}
                </td>
                <td class="whitespace-nowrap px-3 py-2.5 text-right font-semibold tabular-nums text-red-700">
                  {{ formatCantidad(item.faltante) }} {{ item.unidadMedida }}
                </td>
                <td class="whitespace-nowrap px-3 py-2.5 text-right">
                  <RouterLink
                    :to="`/compras?insumoId=${item.insumoId}&cantidad=${item.faltante}`"
                    :data-testid="`faltante-comprar-btn-${item.insumoId}`"
                    class="inline-flex items-center gap-1 rounded-lg bg-amber-600 px-2.5 py-1 text-xs font-semibold text-white transition-colors hover:bg-amber-700"
                  >
                    <ShoppingCart class="h-3.5 w-3.5" />
                    Comprar faltante
                  </RouterLink>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <div
        v-if="!store.loading && store.recetasActivas.length === 0"
        data-testid="recetas-activas-empty"
        class="mt-5 rounded-xl border border-dashed border-stone-200 bg-stone-50 px-6 py-8 text-center"
      >
        <p class="text-sm font-medium text-stone-800">
          No hay recetas activas disponibles para preparar.
        </p>
        <p class="mt-1 text-xs text-stone-500">
          Configura primero una fórmula activa con su cerveza objetivo e insumos requeridos.
        </p>
        <div class="mt-4">
          <RouterLink
            to="/recetas"
            data-testid="empty-recetas-link"
            class="inline-flex items-center gap-1.5 rounded-lg bg-amber-600 px-4 py-2 text-xs font-medium text-white transition hover:bg-amber-700"
          >
            <BookOpen :size="14" :stroke-width="1.75" aria-hidden="true" />
            <span>Ir a Recetas</span>
          </RouterLink>
        </div>
      </div>

      <form v-else class="mt-5 space-y-5" novalidate @submit.prevent="handlePrepararSubmit">
        <div class="rounded-lg border border-stone-200 bg-stone-50/60 p-4">
          <p class="mb-3 text-xs font-semibold uppercase tracking-wide text-stone-500">
            1. Elige la receta
          </p>
          <div class="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div>
              <label for="produccion-receta" class="block text-xs font-medium text-stone-700">
                Receta
              </label>
              <select
                id="produccion-receta"
                :value="selectedRecetaValue"
                data-testid="select-receta"
                class="mt-1 w-full rounded-lg border border-stone-300 bg-white px-3 py-2 text-sm text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
                @change="handleRecetaChange"
              >
                <option value="">Selecciona una receta...</option>
                <option
                  v-for="receta in store.recetasActivas"
                  :key="receta.id"
                  :value="String(receta.id)"
                >
                  {{ receta.nombre }} — {{ receta.cervezaNombre }} ({{ formatCantidad(receta.litrosRendimiento) }} L)
                </option>
              </select>
              <p
                v-if="selectedRecetaOption"
                data-testid="selected-receta-info"
                class="mt-1 text-xs text-stone-500"
              >
                Cerveza:
                <span class="font-medium text-stone-700">{{ selectedRecetaOption.cervezaNombre }}</span>
                · Rinde:
                <span class="font-medium tabular-nums text-stone-700">
                  {{ formatCantidad(selectedRecetaOption.litrosRendimiento) }} L
                </span>
              </p>
            </div>

            <div>
              <label for="produccion-observacion" class="block text-xs font-medium text-stone-700">
                Nota (opcional)
              </label>
              <input
                id="produccion-observacion"
                v-model="observacion"
                type="text"
                maxlength="255"
                data-testid="input-observacion"
                placeholder="Ej. Preparación turno mañana"
                class="mt-1 w-full rounded-lg border border-stone-300 bg-white px-3 py-2 text-sm text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
              />
              <p
                v-if="localObservacionError"
                data-testid="error-observacion"
                class="mt-1 text-xs text-red-600"
              >
                {{ localObservacionError }}
              </p>
            </div>
          </div>
        </div>

        <div
          v-if="store.loadingPrevisualizacion"
          data-testid="previsualizacion-loading"
          class="space-y-2 rounded-lg border border-stone-200 bg-stone-50 p-4"
        >
          <div class="h-4 w-52 animate-pulse rounded bg-stone-200" />
          <div class="h-10 animate-pulse rounded bg-stone-200/70" />
        </div>

        <div
          v-else-if="store.previsualizacion"
          data-testid="previsualizacion-panel"
          class="rounded-lg border border-stone-200 bg-stone-50 p-4"
        >
          <div class="flex flex-wrap items-center justify-between gap-2">
            <div>
              <p class="text-xs font-semibold uppercase tracking-wide text-stone-500">
                2. Ingredientes necesarios
              </p>
              <h3 class="mt-0.5 text-sm font-semibold text-stone-900">
                {{ store.previsualizacion.recetaNombre }}
              </h3>
              <p class="text-xs text-stone-500">
                Cerveza:
                <span class="font-medium text-stone-700">{{ store.previsualizacion.cervezaNombre }}</span>
                · Rinde:
                <span class="font-medium tabular-nums text-stone-700">
                  {{ formatCantidad(store.previsualizacion.litrosRendimiento) }} L
                </span>
              </p>
            </div>
            <span
              data-testid="previsualizacion-estado"
              class="inline-flex rounded-full px-2.5 py-0.5 text-xs font-medium"
              :class="
                store.previsualizacion.puedePreparar
                  ? 'bg-emerald-100 text-emerald-800'
                  : 'bg-red-100 text-red-800'
              "
            >
              {{ store.previsualizacion.puedePreparar ? 'Todo listo' : 'Faltan ingredientes' }}
            </span>
          </div>

          <div class="mt-3 overflow-x-auto rounded-lg border border-stone-200 bg-white">
            <table class="w-full border-collapse text-left text-sm">
              <thead>
                <tr class="border-b border-stone-200 text-xs font-semibold uppercase tracking-wide text-stone-500">
                  <th class="px-3 py-2.5">Ingrediente</th>
                  <th class="px-3 py-2.5 text-right">Necesario</th>
                  <th class="px-3 py-2.5 text-right">Disponible</th>
                  <th class="px-3 py-2.5 text-right">Falta</th>
                  <th class="px-3 py-2.5">Estado</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-stone-100">
                <tr
                  v-for="item in store.previsualizacion.insumos"
                  :key="item.insumoId"
                  :data-testid="`preview-insumo-row-${item.insumoId}`"
                  class="hover:bg-stone-50"
                >
                  <td class="px-3 py-2.5 font-medium text-stone-900">
                    {{ item.nombre }}
                  </td>
                  <td class="whitespace-nowrap px-3 py-2.5 text-right tabular-nums text-stone-800">
                    {{ formatCantidad(item.requerido) }} {{ item.unidadMedida }}
                  </td>
                  <td class="whitespace-nowrap px-3 py-2.5 text-right tabular-nums text-stone-700">
                    {{ formatCantidad(item.disponible) }} {{ item.unidadMedida }}
                  </td>
                  <td
                    class="whitespace-nowrap px-3 py-2.5 text-right tabular-nums"
                    :class="item.suficiente ? 'text-stone-400' : 'font-semibold text-red-700'"
                  >
                    {{ item.suficiente ? '—' : `${formatCantidad(item.faltante)} ${item.unidadMedida}` }}
                  </td>
                  <td class="px-3 py-2.5">
                    <span
                      class="inline-flex rounded-full px-2.5 py-0.5 text-xs font-medium"
                      :class="
                        item.suficiente
                          ? 'bg-emerald-100 text-emerald-800'
                          : 'bg-red-100 text-red-800'
                      "
                    >
                      {{ item.suficiente ? 'Alcanza' : 'Falta' }}
                    </span>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>

        <div
          v-else-if="store.recetaSeleccionadaId === null"
          data-testid="previsualizacion-empty"
          class="rounded-lg border border-dashed border-stone-200 bg-stone-50 py-6 text-center text-sm text-stone-500"
        >
          Elige una receta para ver los ingredientes necesarios.
        </div>

        <div class="flex flex-wrap items-center justify-between gap-4 rounded-lg border border-stone-200 bg-stone-50 px-4 py-3">
          <div class="text-xs text-stone-600">
            <span class="font-semibold uppercase tracking-wide text-stone-500">
              3. Confirmar
            </span>
            <p v-if="selectedRecetaOption" class="mt-0.5 text-sm font-medium text-stone-900">
              Se sumarán
              <span class="font-semibold tabular-nums text-amber-800">
                {{ formatCantidad(selectedRecetaOption.litrosRendimiento) }} L
              </span>
              de {{ selectedRecetaOption.cervezaNombre }} a granel.
            </p>
            <p v-else class="mt-0.5 text-xs text-stone-500">
              Elige una receta para habilitar el botón «Preparar».
            </p>
          </div>

          <button
            type="submit"
            data-testid="preparar-btn"
            :disabled="store.recetaSeleccionadaId === null || store.preparando"
            class="inline-flex items-center gap-2 rounded-lg bg-amber-600 px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-amber-700 disabled:cursor-not-allowed disabled:opacity-60"
          >
            <FlaskConical :size="16" :stroke-width="1.75" aria-hidden="true" />
            <span>{{ store.preparando ? 'Preparando...' : 'Preparar' }}</span>
          </button>
        </div>
      </form>
    </section>

    <section class="rounded-xl border border-stone-200 bg-white p-6 shadow-xs">
      <div>
        <h2 class="text-lg font-semibold text-stone-900">Preparaciones realizadas</h2>
        <p class="text-sm text-stone-500">
          Cervezas preparadas e ingredientes usados.
        </p>
      </div>

      <div
        class="mt-5 grid grid-cols-1 gap-3 rounded-lg border border-stone-200 bg-stone-50 p-4 sm:grid-cols-2 lg:grid-cols-5"
        aria-label="Filtros de producciones"
      >
        <div>
          <label for="filter-receta" class="block text-xs font-medium text-stone-700">
            Receta
          </label>
          <select
            id="filter-receta"
            v-model="filterRecetaId"
            data-testid="filter-receta"
            class="mt-1 w-full rounded-lg border border-stone-300 bg-white px-3 py-2 text-sm text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
            @change="handleFilterChange"
          >
            <option value="">Todas</option>
            <option
              v-for="receta in recetaFilterOptions"
              :key="receta.id"
              :value="String(receta.id)"
            >
              {{ receta.nombre }}
            </option>
          </select>
        </div>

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
            <option
              v-for="cerveza in cervezaFilterOptions"
              :key="cerveza.id"
              :value="String(cerveza.id)"
            >
              {{ cerveza.nombre }}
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

      <div class="mt-5 overflow-x-auto">
        <div
          v-if="store.loading && store.historial.length === 0"
          data-testid="historial-loading"
          class="space-y-2 py-2"
        >
          <div class="h-10 animate-pulse rounded-lg bg-stone-100" />
          <div class="h-10 animate-pulse rounded-lg bg-stone-100" />
        </div>

        <div
          v-else-if="store.historial.length === 0"
          data-testid="historial-empty"
          class="rounded-lg border border-dashed border-stone-200 bg-stone-50 py-10 text-center text-sm text-stone-500"
        >
          No se encontraron preparaciones con los filtros actuales.
        </div>

        <table
          v-else
          data-testid="historial-table"
          class="w-full border-collapse text-left text-sm transition-opacity"
          :class="store.loading ? 'opacity-60' : 'opacity-100'"
        >
          <thead>
            <tr class="border-b border-stone-200 text-xs font-semibold uppercase tracking-wide text-stone-500">
              <th class="py-3 pr-4">Fecha</th>
              <th class="px-3 py-3">Receta</th>
              <th class="px-3 py-3">Cerveza</th>
              <th class="px-3 py-3 text-right">Litros</th>
              <th class="px-3 py-3">Ingredientes usados</th>
              <th class="py-3 pl-3">Nota</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-stone-100">
            <tr
              v-for="produccion in store.historial"
              :key="produccion.id"
              :data-testid="`produccion-row-${produccion.id}`"
              class="align-top hover:bg-stone-50"
            >
              <td class="whitespace-nowrap py-3 pr-4 text-xs text-stone-600">
                {{ formatFechaHora(produccion.fecha) }}
              </td>
              <td class="px-3 py-3 font-medium text-stone-900">
                {{ produccion.recetaNombre }}
              </td>
              <td class="px-3 py-3 text-stone-700">
                {{ produccion.cervezaNombre }}
              </td>
              <td class="whitespace-nowrap px-3 py-3 text-right font-medium tabular-nums text-emerald-700">
                +{{ formatCantidad(produccion.litrosProducidos) }} L
              </td>
              <td class="px-3 py-3">
                <ul class="space-y-1 text-xs text-stone-700">
                  <li
                    v-for="insumo in produccion.insumos"
                    :key="insumo.insumoId"
                    class="flex items-center justify-between gap-3"
                  >
                    <span class="font-medium text-stone-800">{{ insumo.insumoNombre }}</span>
                    <span class="whitespace-nowrap tabular-nums text-stone-600">
                      {{ formatCantidad(insumo.cantidadConsumida) }} {{ insumo.unidadMedida }}
                    </span>
                  </li>
                </ul>
              </td>
              <td class="py-3 pl-3 text-xs text-stone-600">
                {{ produccion.observacion?.trim() || '—' }}
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <div
      v-if="confirmarModalOpen"
      data-testid="confirmar-preparar-modal"
      class="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4"
    >
      <div class="w-full max-w-md rounded-xl border border-stone-200 bg-white p-6 shadow-xl">
        <div class="flex items-start gap-3">
          <div class="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-amber-100 text-amber-700">
            <AlertTriangle class="h-5 w-5" />
          </div>
          <div>
            <h3 class="text-base font-semibold text-stone-900">Confirmar preparación</h3>
            <p class="mt-1 text-sm text-stone-600">
              La preparación descuenta insumos e incrementa el stock de cerveza de forma definitiva (no se puede anular).
            </p>
          </div>
        </div>

        <div
          v-if="selectedRecetaOption"
          class="mt-4 rounded-lg border border-stone-200 bg-stone-50 p-3.5 text-sm"
        >
          <div class="flex items-center justify-between gap-2">
            <span class="font-semibold text-stone-900">{{ selectedRecetaOption.nombre }}</span>
            <span class="rounded-full bg-emerald-100 px-2.5 py-0.5 text-xs font-semibold tabular-nums text-emerald-800">
              +{{ formatCantidad(selectedRecetaOption.litrosRendimiento) }} L
            </span>
          </div>
          <p class="mt-0.5 text-xs text-stone-500">
            Cerveza: {{ selectedRecetaOption.cervezaNombre }}
          </p>
          <ul class="mt-3 space-y-1 border-t border-stone-200 pt-2.5 text-xs text-stone-700">
            <li
              v-for="ing in selectedRecetaOption.insumos"
              :key="ing.insumoId"
              class="flex items-center justify-between gap-3"
            >
              <span>{{ ing.insumoNombre }}</span>
              <span class="font-medium tabular-nums">
                -{{ formatCantidad(ing.cantidad) }} {{ ing.unidadMedida }}
              </span>
            </li>
          </ul>
          <p v-if="observacion.trim()" class="mt-2.5 border-t border-stone-200 pt-2 text-xs text-stone-600">
            Nota: {{ observacion.trim() }}
          </p>
        </div>

        <div class="mt-5 flex justify-end gap-2">
          <button
            type="button"
            data-testid="cancelar-preparar-btn"
            :disabled="store.preparando"
            class="rounded-lg border border-stone-300 bg-white px-4 py-2 text-sm font-medium text-stone-700 transition-colors hover:bg-stone-50 disabled:opacity-50"
            @click="closeConfirmarModal"
          >
            Cancelar
          </button>
          <button
            type="button"
            data-testid="confirmar-preparar-btn"
            :disabled="store.preparando"
            class="rounded-lg bg-amber-600 px-4 py-2 text-sm font-semibold text-white transition-colors hover:bg-amber-700 disabled:opacity-50"
            @click="handleConfirmarPreparar"
          >
            {{ store.preparando ? 'Preparando...' : 'Confirmar y preparar' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>
