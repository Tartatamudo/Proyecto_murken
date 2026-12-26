<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { RefreshCw } from 'lucide-vue-next'
import { debounce } from '@/utils/debounce'
import { formatCantidad } from '@/utils/formatters'
import { getLitrosEquivalentes } from '@/utils/numbers'
import { useStockStore } from '../store'
import { CAPACIDADES_BARRIL, type CapacidadBarril } from '../types'

const store = useStockStore()

const filterQ = ref(store.filters.q ?? '')
const filterSoloEnAlerta = ref(Boolean(store.filters.soloEnAlerta))
const filterSoloActivos = ref(Boolean(store.filters.soloActivos))
const filterCapacidad = ref<string>(
  store.filters.capacidadLitros !== undefined && store.filters.capacidadLitros !== null
    ? String(store.filters.capacidadLitros)
    : '',
)

const hasAnyRows = computed(
  () => store.insumos.length > 0 || store.cervezas.length > 0 || store.barriles.length > 0,
)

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

        <div class="flex items-center gap-2">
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

        <div class="mt-4 overflow-x-auto">
          <div
            v-if="store.insumos.length === 0"
            data-testid="insumos-empty"
            class="rounded-lg border border-dashed border-stone-200 bg-stone-50 py-8 text-center text-sm text-stone-500"
          >
            No hay insumos registrados con los filtros actuales.
          </div>

          <table v-else data-testid="insumos-table" class="w-full border-collapse text-left text-sm">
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
                </td>
              </tr>
            </tbody>
          </table>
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

        <div class="mt-4 overflow-x-auto">
          <div
            v-if="store.cervezas.length === 0"
            data-testid="cervezas-empty"
            class="rounded-lg border border-dashed border-stone-200 bg-stone-50 py-8 text-center text-sm text-stone-500"
          >
            No hay cervezas a granel registradas con los filtros actuales.
          </div>

          <table v-else data-testid="cervezas-table" class="w-full border-collapse text-left text-sm">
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

        <div class="mt-4 overflow-x-auto">
          <div
            v-if="store.barriles.length === 0"
            data-testid="barriles-empty"
            class="rounded-lg border border-dashed border-stone-200 bg-stone-50 py-8 text-center text-sm text-stone-500"
          >
            No hay barriles llenos registrados con los filtros actuales.
          </div>

          <table v-else data-testid="barriles-table" class="w-full border-collapse text-left text-sm">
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
      </section>
    </div>
  </div>
</template>
