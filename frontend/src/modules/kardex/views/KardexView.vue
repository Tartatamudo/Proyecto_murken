<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { Download } from 'lucide-vue-next'
import { downloadCsv } from '@/utils/csv'
import {
  formatCantidad,
  formatFechaHora,
  formatItemTipoKardex,
  formatOrigenKardex,
  formatTipoMovimiento,
} from '@/utils/formatters'
import { useKardexStore } from '../store'
import {
  CAPACIDADES_BARRIL,
  ITEM_TIPOS_KARDEX,
  ORIGENES_MOVIMIENTO_KARDEX,
  TIPOS_MOVIMIENTO_KARDEX,
  type ItemTipoKardex,
  type KardexFilter,
  type OrigenMovimientoKardex,
  type TipoMovimientoKardex,
} from '../types'

const store = useKardexStore()

const filterItemTipo = ref<ItemTipoKardex | ''>('')
const filterTipoMovimiento = ref<TipoMovimientoKardex | ''>('')
const filterOrigenTipo = ref<OrigenMovimientoKardex | ''>('')
const filterCapacidadBarril = ref<string>('')
const filterDesde = ref('')
const filterHasta = ref('')

const currentPageDisplay = computed(() => (store.totalPages > 0 ? store.page + 1 : 1))
const totalPagesDisplay = computed(() => Math.max(store.totalPages, 1))

function formatDescripcion(descripcion: string | null): string {
  const trimmed = descripcion?.trim()
  return trimmed ? trimmed : '—'
}

function buildFilterPayload(): KardexFilter {
  const next: KardexFilter = {}

  if (filterItemTipo.value) {
    next.itemTipo = filterItemTipo.value
  }
  if (filterTipoMovimiento.value) {
    next.tipoMovimiento = filterTipoMovimiento.value
  }
  if (filterOrigenTipo.value) {
    next.origenTipo = filterOrigenTipo.value
  }
  if (filterCapacidadBarril.value !== '') {
    const parsed = Number(filterCapacidadBarril.value)
    if (Number.isFinite(parsed)) {
      next.capacidadBarrilLitros = parsed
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
  void store.applyFilters(buildFilterPayload())
}

function handleClearFilters(): void {
  filterItemTipo.value = ''
  filterTipoMovimiento.value = ''
  filterOrigenTipo.value = ''
  filterCapacidadBarril.value = ''
  filterDesde.value = ''
  filterHasta.value = ''
  void store.resetFilters()
}

function handlePrevPage(): void {
  void store.prevPage()
}

function handleNextPage(): void {
  void store.nextPage()
}

function handleExportCsv(): void {
  if (store.items.length === 0) {
    return
  }
  downloadCsv(
    'murken-movimientos-kardex.csv',
    ['ID', 'Fecha', 'Producto', 'Categoría', 'Unidad', 'Movimiento', 'Operación', 'Cantidad', 'Quedó en', 'Nota'],
    store.items.map((mov) => [
      mov.id,
      formatFechaHora(mov.fecha),
      mov.itemNombre,
      formatItemTipoKardex(mov.itemTipo),
      mov.unidadMedida,
      formatTipoMovimiento(mov.tipoMovimiento),
      `${formatOrigenKardex(mov.origenTipo)} #${mov.origenId}`,
      mov.cantidad,
      mov.saldoResultante,
      mov.descripcion?.trim() || '',
    ]),
  )
}

onMounted(() => {
  void store.fetchMovimientos(0)
})
</script>

<template>
  <div class="space-y-6">
    <section class="rounded-xl border border-stone-200 bg-white p-6 shadow-xs">
      <div class="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h2 class="text-lg font-semibold text-stone-900">Movimientos</h2>
          <p class="text-sm text-stone-500">
            Historial de entradas y salidas de insumos, cerveza y barriles.
          </p>
        </div>
        <button
          type="button"
          data-testid="export-kardex-csv"
          :disabled="store.items.length === 0"
          class="inline-flex items-center gap-2 rounded-lg border border-stone-300 bg-white px-3.5 py-2 text-xs font-semibold text-stone-700 transition-colors hover:bg-stone-50 disabled:cursor-not-allowed disabled:opacity-50"
          @click="handleExportCsv"
        >
          <Download class="h-4 w-4" />
          Exportar CSV
        </button>
      </div>

      <div
        class="mt-5 grid grid-cols-1 gap-3 rounded-lg border border-stone-200 bg-stone-50 p-4 sm:grid-cols-2 lg:grid-cols-3"
        aria-label="Filtros de movimientos"
      >
        <div>
          <label for="kardex-item-tipo" class="block text-xs font-medium text-stone-700">
            Categoría
          </label>
          <select
            id="kardex-item-tipo"
            v-model="filterItemTipo"
            data-testid="filter-item-tipo"
            class="mt-1 w-full rounded-lg border border-stone-300 bg-white px-3 py-2 text-sm text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
            @change="handleFilterChange"
          >
            <option value="">Todas</option>
            <option v-for="tipo in ITEM_TIPOS_KARDEX" :key="tipo" :value="tipo">
              {{ formatItemTipoKardex(tipo) }}
            </option>
          </select>
        </div>

        <div>
          <label for="kardex-tipo-movimiento" class="block text-xs font-medium text-stone-700">
            Movimiento
          </label>
          <select
            id="kardex-tipo-movimiento"
            v-model="filterTipoMovimiento"
            data-testid="filter-tipo-movimiento"
            class="mt-1 w-full rounded-lg border border-stone-300 bg-white px-3 py-2 text-sm text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
            @change="handleFilterChange"
          >
            <option value="">Todos</option>
            <option v-for="mov in TIPOS_MOVIMIENTO_KARDEX" :key="mov" :value="mov">
              {{ formatTipoMovimiento(mov) }}
            </option>
          </select>
        </div>

        <div>
          <label for="kardex-origen-tipo" class="block text-xs font-medium text-stone-700">
            Operación
          </label>
          <select
            id="kardex-origen-tipo"
            v-model="filterOrigenTipo"
            data-testid="filter-origen-tipo"
            class="mt-1 w-full rounded-lg border border-stone-300 bg-white px-3 py-2 text-sm text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
            @change="handleFilterChange"
          >
            <option value="">Todas</option>
            <option v-for="origen in ORIGENES_MOVIMIENTO_KARDEX" :key="origen" :value="origen">
              {{ formatOrigenKardex(origen) }}
            </option>
          </select>
        </div>

        <div>
          <label for="kardex-capacidad-barril" class="block text-xs font-medium text-stone-700">
            Tamaño de barril
          </label>
          <select
            id="kardex-capacidad-barril"
            v-model="filterCapacidadBarril"
            data-testid="filter-capacidad-barril"
            class="mt-1 w-full rounded-lg border border-stone-300 bg-white px-3 py-2 text-sm text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
            @change="handleFilterChange"
          >
            <option value="">Todos</option>
            <option v-for="capacidad in CAPACIDADES_BARRIL" :key="capacidad" :value="String(capacidad)">
              {{ capacidad }} L
            </option>
          </select>
        </div>

        <div>
          <label for="kardex-desde" class="block text-xs font-medium text-stone-700">
            Desde
          </label>
          <input
            id="kardex-desde"
            v-model="filterDesde"
            type="date"
            data-testid="filter-desde"
            class="mt-1 w-full rounded-lg border border-stone-300 bg-white px-3 py-2 text-sm text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
            @change="handleFilterChange"
          />
        </div>

        <div>
          <label for="kardex-hasta" class="block text-xs font-medium text-stone-700">
            Hasta
          </label>
          <input
            id="kardex-hasta"
            v-model="filterHasta"
            type="date"
            data-testid="filter-hasta"
            class="mt-1 w-full rounded-lg border border-stone-300 bg-white px-3 py-2 text-sm text-stone-900 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200"
            @change="handleFilterChange"
          />
        </div>

        <div class="flex items-end sm:col-span-2 lg:col-span-3 lg:justify-end">
          <button
            type="button"
            data-testid="clear-filters-btn"
            class="rounded-lg border border-stone-300 bg-white px-3.5 py-2 text-xs font-medium text-stone-700 transition hover:bg-stone-100"
            @click="handleClearFilters"
          >
            Limpiar filtros
          </button>
        </div>
      </div>

      <p
        v-if="store.error"
        data-testid="page-error"
        class="mt-4 rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700"
      >
        {{ store.error }}
      </p>

      <div class="mt-5 overflow-x-auto">
        <div
          v-if="store.loading && store.items.length === 0"
          data-testid="kardex-loading"
          class="space-y-2 py-2"
        >
          <div class="h-10 animate-pulse rounded-lg bg-stone-100" />
          <div class="h-10 animate-pulse rounded-lg bg-stone-100" />
          <div class="h-10 animate-pulse rounded-lg bg-stone-100" />
        </div>

        <div
          v-else-if="store.items.length === 0"
          data-testid="kardex-empty"
          class="rounded-lg border border-dashed border-stone-200 bg-stone-50 py-10 text-center text-sm text-stone-500"
        >
          No se encontraron movimientos con los filtros actuales.
        </div>

        <table
          v-else
          data-testid="kardex-table"
          class="w-full border-collapse text-left text-sm transition-opacity"
          :class="store.loading ? 'opacity-60' : 'opacity-100'"
        >
          <thead>
            <tr class="border-b border-stone-200 text-xs font-semibold uppercase tracking-wide text-stone-500">
              <th class="py-3 pr-4">Fecha</th>
              <th class="px-3 py-3">Producto</th>
              <th class="px-3 py-3">Categoría</th>
              <th class="px-3 py-3">Unidad</th>
              <th class="px-3 py-3">Movimiento</th>
              <th class="px-3 py-3">Operación</th>
              <th class="px-3 py-3 text-right">Cantidad</th>
              <th class="px-3 py-3 text-right">Quedó en</th>
              <th class="py-3 pl-3">Nota</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-stone-100">
            <tr
              v-for="mov in store.items"
              :key="mov.id"
              :data-testid="`kardex-row-${mov.id}`"
              class="hover:bg-stone-50"
            >
              <td class="whitespace-nowrap py-3 pr-4 text-xs text-stone-600">
                {{ formatFechaHora(mov.fecha) }}
              </td>
              <td class="px-3 py-3 font-medium text-stone-900">
                {{ mov.itemNombre }}
              </td>
              <td class="px-3 py-3">
                <span
                  :data-testid="`item-tipo-badge-${mov.id}`"
                  class="inline-flex rounded-full bg-stone-100 px-2.5 py-0.5 text-xs font-medium text-stone-700"
                >
                  {{ formatItemTipoKardex(mov.itemTipo) }}
                </span>
              </td>
              <td class="px-3 py-3 text-stone-600">
                {{ mov.unidadMedida }}
              </td>
              <td class="px-3 py-3">
                <span
                  :data-testid="`movimiento-badge-${mov.id}`"
                  class="inline-flex rounded-full px-2.5 py-0.5 text-xs font-medium"
                  :class="
                    mov.tipoMovimiento === 'ENTRADA'
                      ? 'bg-emerald-100 text-emerald-800'
                      : 'bg-red-100 text-red-800'
                  "
                >
                  {{ formatTipoMovimiento(mov.tipoMovimiento) }}
                </span>
              </td>
              <td class="whitespace-nowrap px-3 py-3 text-xs text-stone-700">
                <span class="font-medium text-stone-800">{{ formatOrigenKardex(mov.origenTipo) }}</span>
                <span class="ml-1 tabular-nums text-stone-500">#{{ mov.origenId }}</span>
              </td>
              <td class="whitespace-nowrap px-3 py-3 text-right tabular-nums text-stone-900">
                {{ formatCantidad(mov.cantidad) }}
              </td>
              <td class="whitespace-nowrap px-3 py-3 text-right font-medium tabular-nums text-stone-900">
                {{ formatCantidad(mov.saldoResultante) }}
              </td>
              <td class="py-3 pl-3 text-xs text-stone-600">
                {{ formatDescripcion(mov.descripcion) }}
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <div
        v-if="!store.loading || store.items.length > 0"
        data-testid="pagination-bar"
        class="mt-5 flex flex-wrap items-center justify-between gap-3 border-t border-stone-200 pt-4 text-xs text-stone-600"
      >
        <p data-testid="total-elements">
          Total de movimientos:
          <span class="font-semibold tabular-nums text-stone-900">{{ store.totalElements }}</span>
        </p>

        <div class="flex items-center gap-3">
          <span data-testid="page-indicator" class="font-medium tabular-nums text-stone-700">
            Página {{ currentPageDisplay }} de {{ totalPagesDisplay }}
          </span>

          <div class="inline-flex items-center gap-2">
            <button
              type="button"
              data-testid="prev-page-btn"
              :disabled="store.loading || store.first || store.page <= 0"
              class="rounded-lg border border-stone-300 bg-white px-3 py-1.5 text-xs font-medium text-stone-700 transition hover:bg-stone-100 disabled:cursor-not-allowed disabled:opacity-50"
              @click="handlePrevPage"
            >
              Anterior
            </button>
            <button
              type="button"
              data-testid="next-page-btn"
              :disabled="store.loading || store.last || store.page + 1 >= store.totalPages"
              class="rounded-lg border border-stone-300 bg-white px-3 py-1.5 text-xs font-medium text-stone-700 transition hover:bg-stone-100 disabled:cursor-not-allowed disabled:opacity-50"
              @click="handleNextPage"
            >
              Siguiente
            </button>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>
