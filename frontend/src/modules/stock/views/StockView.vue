<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { Download, RefreshCw } from 'lucide-vue-next'
import { debounce } from '@/utils/debounce'
import { downloadCsv } from '@/utils/csv'
import { formatCantidad } from '@/utils/formatters'
import { useStockStore } from '../store'
import {
  CAPACIDADES_BARRIL,
  type CapacidadBarril,
  type StockBarrilItem,
  type StockInsumoItem,
} from '../types'

const store = useStockStore()

const filterQ = ref('')
const filterSoloEnAlerta = ref(false)
const filterSoloActivos = ref(false)
const filterCapacidad = ref<string>('')

const hasAnyRows = computed(
  () => store.insumos.length > 0 || store.cervezas.length > 0 || store.barriles.length > 0,
)

function getLitrosEquivalentes(item: StockBarrilItem): number {
  if (item.litrosEquivalentes !== undefined && item.litrosEquivalentes !== null) {
    return Number(item.litrosEquivalentes)
  }
  return item.capacidadLitros * item.cantidadLlenos
}

function getStockBarWidth(item: StockInsumoItem): number {
  if (item.stockMinimo <= 0) {
    return item.stockActual > 0 ? 100 : 0
  }
  return Math.min(100, Math.max(4, Math.round((item.stockActual / (item.stockMinimo * 1.5)) * 100)))
}

function getStockBarColor(item: StockInsumoItem): string {
  if (item.enAlerta || item.stockActual <= item.stockMinimo) {
    return 'bg-red-500'
  }
  if (item.stockMinimo > 0 && item.stockActual <= item.stockMinimo * 1.5) {
    return 'bg-amber-500'
  }
  return 'bg-emerald-500'
}

function handleExportCsv(): void {
  if (!hasAnyRows.value) {
    return
  }
  const rows: (string | number)[][] = []
  for (const insumo of store.insumos) {
    rows.push([
      'Insumos',
      insumo.nombre,
      insumo.unidadMedida,
      insumo.stockActual,
      insumo.stockMinimo,
      `${insumo.activo ? 'Activo' : 'Inactivo'} / ${insumo.enAlerta ? 'Bajo mínimo' : 'Bien'}`,
    ])
  }
  for (const cerveza of store.cervezas) {
    rows.push([
      'Cervezas a granel',
      cerveza.nombre,
      cerveza.estilo?.trim() || 'Sin estilo',
      `${cerveza.stockLitros} L`,
      '',
      cerveza.activo ? 'Activa' : 'Inactiva',
    ])
  }
  for (const barril of store.barriles) {
    rows.push([
      'Barriles llenos',
      barril.cervezaNombre,
      `${barril.capacidadLitros} L`,
      barril.cantidadLlenos,
      `${getLitrosEquivalentes(barril)} L`,
      'Disponible',
    ])
  }
  downloadCsv(
    'murken-inventario.csv',
    ['Sección', 'Producto / Cerveza', 'Unidad / Detalle', 'Disponible', 'Mínimo / Litros equiv.', 'Estado'],
    rows,
  )
}

function parseCapacidad(): CapacidadBarril | null {
  if (filterCapacidad.value === '') {
    return null
  }
  const parsed = Number(filterCapacidad.value) as CapacidadBarril
  return CAPACIDADES_BARRIL.includes(parsed) ? parsed : null
}

function handleFilterChange(): void {
  void store.setFilters({
    q: filterQ.value,
    soloEnAlerta: filterSoloEnAlerta.value,
    soloActivos: filterSoloActivos.value,
    capacidadLitros: parseCapacidad(),
  })
}

const debouncedSearch = debounce(() => {
  handleFilterChange()
}, 250)

function handleSearchInput(): void {
  debouncedSearch()
}

function handleClearFilters(): void {
  debouncedSearch.cancel()
  filterQ.value = ''
  filterSoloEnAlerta.value = false
  filterSoloActivos.value = false
  filterCapacidad.value = ''
  void store.resetFilters()
}

function handleRefresh(): void {
  void store.fetchStockGlobal()
}

onMounted(() => {
  void store.fetchStockGlobal()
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
          <h2 class="text-lg font-semibold text-stone-900">Inventario</h2>
          <p class="text-sm text-stone-500">
            Cantidades disponibles hoy en insumos, cerveza a granel y barriles.
          </p>
        </div>

        <div class="flex flex-wrap items-center gap-2">
          <button
            type="button"
            data-testid="export-stock-csv"
            :disabled="!hasAnyRows"
            class="inline-flex items-center gap-1.5 rounded-lg border border-stone-300 bg-white px-3.5 py-1.5 text-sm font-medium text-stone-700 transition hover:bg-stone-100 disabled:cursor-not-allowed disabled:opacity-50"
            @click="handleExportCsv"
          >
            <Download :size="14" :stroke-width="1.75" aria-hidden="true" />
            <span>Exportar CSV</span>
          </button>

          <button
            type="button"
            data-testid="refresh-stock-btn"
            :disabled="store.loading"
            class="inline-flex items-center gap-1.5 rounded-lg border border-stone-300 bg-white px-3.5 py-1.5 text-sm font-medium text-stone-700 transition hover:bg-stone-100 disabled:cursor-not-allowed disabled:opacity-60"
            @click="handleRefresh"
          >
            <RefreshCw
              :size="14"
              :stroke-width="1.75"
              :class="store.loading ? 'animate-spin' : ''"
              aria-hidden="true"
            />
            <span>{{ store.loading ? 'Actualizando...' : 'Actualizar' }}</span>
          </button>
        </div>
      </div>

      <div
        class="mt-5 grid grid-cols-1 gap-3 rounded-lg border border-stone-200 bg-stone-50 p-4 sm:grid-cols-2 lg:grid-cols-5"
        role="region"
        aria-label="Filtros de inventario"
      >
        <div class="sm:col-span-2">
          <label for="stock-filter-q" class="block text-xs font-medium text-stone-700">
            Buscar
          </label>
          <input
            id="stock-filter-q"
            v-model="filterQ"
            type="search"
            data-testid="filter-q"
            placeholder="Buscar insumo o cerveza..."
            class="mt-1 w-full rounded-lg border border-stone-300 bg-white px-3 py-2 text-sm text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
            @input="handleSearchInput"
          />
        </div>

        <div>
          <label for="stock-filter-capacidad" class="block text-xs font-medium text-stone-700">
            Tamaño de barril
          </label>
          <select
            id="stock-filter-capacidad"
            v-model="filterCapacidad"
            data-testid="filter-capacidad"
            class="mt-1 w-full rounded-lg border border-stone-300 bg-white px-3 py-2 text-sm text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
            @change="handleFilterChange"
          >
            <option value="">Todos</option>
            <option v-for="capacidad in CAPACIDADES_BARRIL" :key="capacidad" :value="String(capacidad)">
              {{ capacidad }} L
            </option>
          </select>
        </div>

        <div class="flex flex-col justify-center gap-2 pt-1 sm:pt-4">
          <label class="inline-flex cursor-pointer items-center gap-2 text-xs font-medium text-stone-700">
            <input
              v-model="filterSoloEnAlerta"
              type="checkbox"
              data-testid="filter-solo-alerta"
              class="h-4 w-4 rounded border-stone-300 text-amber-600 focus:ring-amber-500"
              @change="handleFilterChange"
            />
            <span>Solo bajo mínimo</span>
          </label>

          <label class="inline-flex cursor-pointer items-center gap-2 text-xs font-medium text-stone-700">
            <input
              v-model="filterSoloActivos"
              type="checkbox"
              data-testid="filter-solo-activos"
              class="h-4 w-4 rounded border-stone-300 text-amber-600 focus:ring-amber-500"
              @change="handleFilterChange"
            />
            <span>Solo activos</span>
          </label>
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
        v-if="store.error"
        data-testid="page-error"
        role="alert"
        class="mt-4 rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700"
      >
        {{ store.error }}
      </p>

      <div
        data-testid="stock-summary"
        class="mt-5 grid grid-cols-1 gap-4 sm:grid-cols-3"
      >
        <div
          data-testid="kpi-insumos"
          class="rounded-lg border p-4"
          :class="
            store.totalInsumosEnAlerta > 0
              ? 'border-red-200 bg-red-50/70'
              : 'border-stone-200 bg-stone-50'
          "
        >
          <p class="text-xs font-medium uppercase tracking-wide text-stone-500">
            Insumos
          </p>
          <div class="mt-1 flex items-baseline gap-2">
            <span class="text-2xl font-semibold tabular-nums text-stone-900">
              {{ store.insumos.length }}
            </span>
            <span
              data-testid="kpi-insumos-alerta"
              class="inline-flex rounded-full px-2 py-0.5 text-xs font-semibold tabular-nums"
              :class="
                store.totalInsumosEnAlerta > 0
                  ? 'bg-red-100 text-red-800'
                  : 'bg-emerald-100 text-emerald-800'
              "
            >
              {{ store.totalInsumosEnAlerta > 0 ? `${store.totalInsumosEnAlerta} bajo mínimo` : 'todo bien' }}
            </span>
          </div>
        </div>

        <div
          data-testid="kpi-granel"
          class="rounded-lg border border-stone-200 bg-stone-50 p-4"
        >
          <p class="text-xs font-medium uppercase tracking-wide text-stone-500">
            Cerveza a granel
          </p>
          <div class="mt-1 flex items-baseline gap-2">
            <span
              data-testid="kpi-litros-granel"
              class="text-2xl font-semibold tabular-nums text-stone-900"
            >
              {{ formatCantidad(store.totalLitrosGranel) }} L
            </span>
            <span class="text-xs text-stone-500">
              ({{ store.cervezas.length }} cervezas)
            </span>
          </div>
        </div>

        <div
          data-testid="kpi-barriles"
          class="rounded-lg border border-stone-200 bg-stone-50 p-4"
        >
          <p class="text-xs font-medium uppercase tracking-wide text-stone-500">
            Barriles llenos
          </p>
          <div class="mt-1 flex items-baseline gap-2">
            <span
              data-testid="kpi-total-barriles"
              class="text-2xl font-semibold tabular-nums text-stone-900"
            >
              {{ store.totalBarrilesLlenos }}
            </span>
            <span
              data-testid="kpi-litros-barriles"
              class="text-xs font-medium tabular-nums text-amber-800"
            >
              {{ formatCantidad(store.totalLitrosEnBarriles) }} L en total
            </span>
          </div>
        </div>
      </div>
    </section>

    <div
      v-if="store.loading && !hasAnyRows"
      data-testid="stock-loading"
      class="space-y-4 rounded-xl border border-stone-200 bg-white p-6 shadow-xs"
    >
      <div class="h-5 w-40 animate-pulse rounded bg-stone-200" />
      <div class="space-y-2">
        <div class="h-10 animate-pulse rounded-lg bg-stone-100" />
        <div class="h-10 animate-pulse rounded-lg bg-stone-100" />
        <div class="h-10 animate-pulse rounded-lg bg-stone-100" />
      </div>
    </div>

    <div
      v-else
      class="space-y-6 transition-opacity"
      :class="store.loading ? 'opacity-60' : 'opacity-100'"
    >
      <section
        aria-labelledby="heading-stock-insumos"
        data-testid="section-insumos"
        class="rounded-xl border border-stone-200 bg-white p-6 shadow-xs"
      >
        <div class="flex flex-wrap items-center justify-between gap-2">
          <div>
            <h3 id="heading-stock-insumos" class="text-base font-semibold text-stone-900">
              Insumos
            </h3>
            <p class="text-xs text-stone-500">
              Cantidad disponible de cada ingrediente frente a su mínimo.
            </p>
          </div>
          <span class="text-xs font-medium tabular-nums text-stone-500">
            {{ store.insumos.length }}
          </span>
        </div>

        <div class="mt-4">
          <div
            v-if="store.insumos.length === 0"
            data-testid="insumos-empty"
            class="rounded-lg border border-dashed border-stone-200 bg-stone-50 py-8 text-center text-sm text-stone-500"
          >
            No hay insumos registrados con los filtros actuales.
          </div>

          <template v-else>
            <!-- Mobile cards (B5) -->
            <div class="space-y-2.5 md:hidden">
              <div
                v-for="item in store.insumos"
                :key="`insumo-card-${item.id}`"
                class="rounded-xl border border-stone-200 bg-stone-50/70 p-3.5"
              >
                <div class="flex items-start justify-between gap-2">
                  <div>
                    <p class="font-semibold text-stone-900">{{ item.nombre }}</p>
                    <p class="text-xs text-stone-500">
                      {{ item.activo ? 'Activo' : 'Inactivo' }} · Unidad: {{ item.unidadMedida }}
                    </p>
                  </div>
                  <span
                    class="inline-flex rounded-full px-2.5 py-0.5 text-xs font-semibold"
                    :class="
                      item.enAlerta
                        ? 'bg-red-100 text-red-800'
                        : 'bg-emerald-100 text-emerald-800'
                    "
                  >
                    {{ item.enAlerta ? 'Bajo mínimo' : 'Bien' }}
                  </span>
                </div>
                <div class="mt-2.5 flex items-baseline justify-between text-xs">
                  <span class="font-semibold tabular-nums text-stone-900">
                    {{ formatCantidad(item.stockActual) }} {{ item.unidadMedida }}
                  </span>
                  <span class="tabular-nums text-stone-500">
                    Mín: {{ formatCantidad(item.stockMinimo) }} {{ item.unidadMedida }}
                  </span>
                </div>
                <div class="mt-1.5 h-2 w-full overflow-hidden rounded-full bg-stone-200">
                  <div
                    class="h-full rounded-full transition-all"
                    :class="getStockBarColor(item)"
                    :style="{ width: `${getStockBarWidth(item)}%` }"
                  />
                </div>
              </div>
            </div>

            <!-- Desktop table -->
            <div class="hidden overflow-x-auto md:block">
              <table data-testid="insumos-table" class="w-full border-collapse text-left text-sm">
                <thead>
                  <tr class="border-b border-stone-200 text-xs font-semibold uppercase tracking-wide text-stone-500">
                    <th class="py-3 pr-4">Nombre</th>
                    <th class="px-3 py-3">Unidad</th>
                    <th class="px-3 py-3 text-right">Disponible</th>
                    <th class="px-3 py-3 text-right">Mínimo</th>
                    <th class="px-3 py-3">Estado</th>
                    <th class="py-3 pl-3">Nivel</th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-stone-100">
                  <tr
                    v-for="item in store.insumos"
                    :key="item.id"
                    :data-testid="`insumo-row-${item.id}`"
                    class="hover:bg-stone-50"
                  >
                    <td class="py-3 pr-4 font-medium text-stone-900">
                      {{ item.nombre }}
                    </td>
                    <td class="px-3 py-3 text-stone-600">
                      {{ item.unidadMedida }}
                    </td>
                    <td class="whitespace-nowrap px-3 py-3 text-right font-semibold tabular-nums text-stone-900">
                      {{ formatCantidad(item.stockActual) }}
                    </td>
                    <td class="whitespace-nowrap px-3 py-3 text-right tabular-nums text-stone-700">
                      {{ formatCantidad(item.stockMinimo) }}
                    </td>
                    <td class="px-3 py-3">
                      <span
                        class="inline-flex rounded-full px-2.5 py-0.5 text-xs font-medium"
                        :class="
                          item.activo
                            ? 'bg-emerald-100 text-emerald-800'
                            : 'bg-stone-200 text-stone-700'
                        "
                      >
                        {{ item.activo ? 'Activo' : 'Inactivo' }}
                      </span>
                    </td>
                    <td class="py-3 pl-3">
                      <div class="flex min-w-[140px] items-center gap-2.5">
                        <div class="h-2 w-20 overflow-hidden rounded-full bg-stone-200">
                          <div
                            :data-testid="`insumo-nivel-bar-${item.id}`"
                            class="h-full rounded-full transition-all"
                            :class="getStockBarColor(item)"
                            :style="{ width: `${getStockBarWidth(item)}%` }"
                          />
                        </div>
                        <span
                          :data-testid="`insumo-alerta-badge-${item.id}`"
                          class="inline-flex rounded-full px-2.5 py-0.5 text-xs font-semibold"
                          :class="
                            item.enAlerta
                              ? 'bg-red-100 text-red-800'
                              : 'bg-emerald-100 text-emerald-800'
                          "
                        >
                          {{ item.enAlerta ? 'Bajo mínimo' : 'Bien' }}
                        </span>
                      </div>
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>
          </template>
        </div>
      </section>

      <section
        aria-labelledby="heading-stock-cervezas"
        data-testid="section-cervezas"
        class="rounded-xl border border-stone-200 bg-white p-6 shadow-xs"
      >
        <div class="flex flex-wrap items-center justify-between gap-2">
          <div>
            <h3 id="heading-stock-cervezas" class="text-base font-semibold text-stone-900">
              Cervezas a granel
            </h3>
            <p class="text-xs text-stone-500">
              Litros disponibles de cada cerveza.
            </p>
          </div>
          <span class="text-xs font-medium tabular-nums text-stone-500">
            {{ store.cervezas.length }}
          </span>
        </div>

        <div class="mt-4">
          <div
            v-if="store.cervezas.length === 0"
            data-testid="cervezas-empty"
            class="rounded-lg border border-dashed border-stone-200 bg-stone-50 py-8 text-center text-sm text-stone-500"
          >
            No hay cervezas a granel registradas con los filtros actuales.
          </div>

          <template v-else>
            <div class="space-y-2.5 md:hidden">
              <div
                v-for="item in store.cervezas"
                :key="`cerveza-card-${item.id}`"
                class="flex items-center justify-between gap-3 rounded-xl border border-stone-200 bg-stone-50/70 p-3.5"
              >
                <div>
                  <p class="font-semibold text-stone-900">{{ item.nombre }}</p>
                  <p class="text-xs text-stone-500">
                    {{ item.estilo?.trim() ? item.estilo : 'Sin estilo' }} · {{ item.activo ? 'Activa' : 'Inactiva' }}
                  </p>
                </div>
                <span class="whitespace-nowrap font-semibold tabular-nums text-stone-900">
                  {{ formatCantidad(item.stockLitros) }} L
                </span>
              </div>
            </div>

            <div class="hidden overflow-x-auto md:block">
              <table data-testid="cervezas-table" class="w-full border-collapse text-left text-sm">
                <thead>
                  <tr class="border-b border-stone-200 text-xs font-semibold uppercase tracking-wide text-stone-500">
                    <th class="py-3 pr-4">Nombre</th>
                    <th class="px-3 py-3">Estilo</th>
                    <th class="px-3 py-3 text-right">Disponible</th>
                    <th class="py-3 pl-3">Estado</th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-stone-100">
                  <tr
                    v-for="item in store.cervezas"
                    :key="item.id"
                    :data-testid="`cerveza-row-${item.id}`"
                    class="hover:bg-stone-50"
                  >
                    <td class="py-3 pr-4 font-medium text-stone-900">
                      {{ item.nombre }}
                    </td>
                    <td class="px-3 py-3 text-stone-600">
                      {{ item.estilo?.trim() ? item.estilo : '—' }}
                    </td>
                    <td class="whitespace-nowrap px-3 py-3 text-right font-semibold tabular-nums text-stone-900">
                      {{ formatCantidad(item.stockLitros) }} L
                    </td>
                    <td class="py-3 pl-3">
                      <span
                        class="inline-flex rounded-full px-2.5 py-0.5 text-xs font-medium"
                        :class="
                          item.activo
                            ? 'bg-emerald-100 text-emerald-800'
                            : 'bg-stone-200 text-stone-700'
                        "
                      >
                        {{ item.activo ? 'Activa' : 'Inactiva' }}
                      </span>
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>
          </template>
        </div>
      </section>

      <section
        aria-labelledby="heading-stock-barriles"
        data-testid="section-barriles"
        class="rounded-xl border border-stone-200 bg-white p-6 shadow-xs"
      >
        <div class="flex flex-wrap items-center justify-between gap-2">
          <div>
            <h3 id="heading-stock-barriles" class="text-base font-semibold text-stone-900">
              Barriles llenos
            </h3>
            <p class="text-xs text-stone-500">
              Barriles llenos de 20, 30 y 50 L disponibles por cerveza.
            </p>
          </div>
          <span class="text-xs font-medium tabular-nums text-stone-500">
            {{ store.barriles.length }}
          </span>
        </div>

        <div class="mt-4">
          <div
            v-if="store.barriles.length === 0"
            data-testid="barriles-empty"
            class="rounded-lg border border-dashed border-stone-200 bg-stone-50 py-8 text-center text-sm text-stone-500"
          >
            No hay barriles llenos registrados con los filtros actuales.
          </div>

          <template v-else>
            <div class="space-y-2.5 md:hidden">
              <div
                v-for="item in store.barriles"
                :key="`barril-card-${item.id}`"
                class="flex items-center justify-between gap-3 rounded-xl border border-stone-200 bg-stone-50/70 p-3.5"
              >
                <div>
                  <p class="font-semibold text-stone-900">{{ item.cervezaNombre }}</p>
                  <span class="mt-1 inline-flex rounded-full bg-amber-100 px-2 py-0.5 text-xs font-medium text-amber-800">
                    Barril {{ item.capacidadLitros }} L
                  </span>
                </div>
                <div class="text-right">
                  <p class="font-semibold tabular-nums text-stone-900">{{ item.cantidadLlenos }} un.</p>
                  <p class="text-xs tabular-nums text-stone-500">
                    {{ formatCantidad(getLitrosEquivalentes(item)) }} L
                  </p>
                </div>
              </div>
            </div>

            <div class="hidden overflow-x-auto md:block">
              <table data-testid="barriles-table" class="w-full border-collapse text-left text-sm">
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
                    v-for="item in store.barriles"
                    :key="item.id"
                    :data-testid="`barril-row-${item.id}`"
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
          </template>
        </div>
      </section>
    </div>
  </div>
</template>
