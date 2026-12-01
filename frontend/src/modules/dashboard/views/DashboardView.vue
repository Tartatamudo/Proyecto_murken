<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { RouterLink } from 'vue-router'
import {
  AlertTriangle,
  ArrowRight,
  Cylinder,
  Droplets,
  FlaskConical,
  Package,
  Receipt,
  RefreshCw,
  ShoppingCart,
} from 'lucide-vue-next'
import type { AlertaStock } from '@/modules/alertas/types'
import type { StockBarrilItem } from '@/modules/stock/types'
import {
  formatCantidad,
  formatFechaHora,
  formatOrigenKardex,
  formatTipoMovimiento,
} from '@/utils/formatters'
import { useDashboardStore } from '../store'
import { LIMITES_OPERACIONES, type KardexMovimiento } from '../types'

interface AccionRapida {
  to: string
  label: string
  icon: typeof ShoppingCart
}

const ACCIONES_RAPIDAS: AccionRapida[] = [
  { to: '/compras', label: 'Registrar compra', icon: ShoppingCart },
  { to: '/produccion', label: 'Preparar cerveza', icon: FlaskConical },
  { to: '/barriles', label: 'Embarrilar', icon: Cylinder },
  { to: '/ventas', label: 'Registrar venta', icon: Receipt },
]

const store = useDashboardStore()

const insumosEnAlertaCount = computed(
  () => store.saldos.insumos.filter((item) => item.enAlerta).length,
)

const hasData = computed(
  () =>
    store.saldos.insumos.length > 0 ||
    store.saldos.cervezas.length > 0 ||
    store.saldos.barriles.length > 0 ||
    store.alertasActivas.length > 0 ||
    store.operacionesRecientes.length > 0,
)

function formatItemKardex(mov: KardexMovimiento): string {
  if (mov.itemTipo === 'BARRIL' && mov.capacidadBarrilLitros) {
    return `${mov.itemNombre} (${mov.capacidadBarrilLitros} L)`
  }
  return mov.itemNombre
}

function formatDescripcion(descripcion: string | null): string {
  const trimmed = descripcion?.trim()
  return trimmed ? trimmed : '—'
}

function getLitrosEquivalentes(item: StockBarrilItem): number {
  if (item.litrosEquivalentes !== undefined && item.litrosEquivalentes !== null) {
    return Number(item.litrosEquivalentes)
  }
  return item.capacidadLitros * item.cantidadLlenos
}

function getNivelPorcentaje(alerta: AlertaStock): number {
  const actual = Number(alerta.stockActual)
  const minimo = Number(alerta.stockMinimo)
  if (!Number.isFinite(actual) || !Number.isFinite(minimo) || minimo <= 0) {
    return 0
  }
  return Math.min(100, Math.max(0, Math.round((actual / minimo) * 100)))
}

function handleLimiteChange(event: Event): void {
  const target = event.target as HTMLSelectElement
  const parsed = Number(target.value)
  if (Number.isFinite(parsed)) {
    void store.cargarDashboard(parsed)
  }
}

function handleRefresh(): void {
  void store.cargarDashboard()
}

onMounted(() => {
  void store.cargarDashboard()
})
</script>

<template>
  <div class="space-y-6">
    <section class="rounded-xl border border-stone-200 bg-white p-6 shadow-xs">
      <div class="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h2 class="text-lg font-semibold text-stone-900">Inicio</h2>
          <p class="text-sm text-stone-500">
            Resumen de tu cervecería hoy.
          </p>
        </div>

        <div class="flex flex-wrap items-center gap-2">
          <button
            type="button"
            data-testid="refresh-dashboard-btn"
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

      <p
        v-if="store.error"
        data-testid="page-error"
        role="alert"
        class="mt-4 rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700"
      >
        {{ store.error }}
      </p>

      <div data-testid="dashboard-kpis" class="mt-5 grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <RouterLink
          to="/alertas"
          data-testid="kpi-alertas"
          class="group rounded-lg border p-4 transition hover:shadow-xs"
          :class="
            store.totalAlertasActivas > 0
              ? 'border-red-300 bg-red-50 hover:border-red-400'
              : 'border-emerald-200 bg-emerald-50/60 hover:border-emerald-300'
          "
        >
          <div class="flex items-center justify-between">
            <p class="text-xs font-medium uppercase tracking-wide text-stone-500">Alertas activas</p>
            <AlertTriangle
              :size="16"
              :stroke-width="1.75"
              :class="store.totalAlertasActivas > 0 ? 'text-red-600' : 'text-emerald-600'"
              aria-hidden="true"
            />
          </div>
          <div class="mt-1.5 flex items-baseline gap-2">
            <span
              data-testid="kpi-alertas-count"
              class="text-2xl font-semibold tabular-nums"
              :class="store.totalAlertasActivas > 0 ? 'text-red-700' : 'text-emerald-700'"
            >
              {{ store.totalAlertasActivas }}
            </span>
            <span class="text-xs text-stone-600">
              {{ store.totalAlertasActivas > 0 ? 'requieren compra' : 'todo bien' }}
            </span>
          </div>
        </RouterLink>

        <RouterLink
          to="/stock"
          data-testid="kpi-insumos"
          class="group rounded-lg border border-stone-200 bg-stone-50 p-4 transition hover:border-amber-300 hover:bg-amber-50/30"
        >
          <div class="flex items-center justify-between">
            <p class="text-xs font-medium uppercase tracking-wide text-stone-500">Insumos</p>
            <Package :size="16" :stroke-width="1.75" class="text-stone-400" aria-hidden="true" />
          </div>
          <div class="mt-1.5 flex items-baseline gap-2">
            <span class="text-2xl font-semibold tabular-nums text-stone-900">
              {{ store.saldos.insumos.length }}
            </span>
            <span
              class="inline-flex rounded-full px-2 py-0.5 text-xs font-semibold tabular-nums"
              :class="
                insumosEnAlertaCount > 0
                  ? 'bg-red-100 text-red-800'
                  : 'bg-emerald-100 text-emerald-800'
              "
            >
              {{ insumosEnAlertaCount > 0 ? `${insumosEnAlertaCount} bajo mínimo` : 'todo bien' }}
            </span>
          </div>
        </RouterLink>

        <RouterLink
          to="/stock"
          data-testid="kpi-granel"
          class="group rounded-lg border border-stone-200 bg-stone-50 p-4 transition hover:border-amber-300 hover:bg-amber-50/30"
        >
          <div class="flex items-center justify-between">
            <p class="text-xs font-medium uppercase tracking-wide text-stone-500">Cerveza a granel</p>
            <Droplets :size="16" :stroke-width="1.75" class="text-stone-400" aria-hidden="true" />
          </div>
          <div class="mt-1.5 flex items-baseline gap-2">
            <span
              data-testid="kpi-litros-granel"
              class="text-2xl font-semibold tabular-nums text-stone-900"
            >
              {{ formatCantidad(store.totalLitrosGranel) }} L
            </span>
            <span class="text-xs text-stone-500">({{ store.saldos.cervezas.length }} cervezas)</span>
          </div>
        </RouterLink>

        <RouterLink
          to="/barriles"
          data-testid="kpi-barriles"
          class="group rounded-lg border border-stone-200 bg-stone-50 p-4 transition hover:border-amber-300 hover:bg-amber-50/30"
        >
          <div class="flex items-center justify-between">
            <p class="text-xs font-medium uppercase tracking-wide text-stone-500">
              Barriles llenos
            </p>
            <Cylinder :size="16" :stroke-width="1.75" class="text-stone-400" aria-hidden="true" />
          </div>
          <div class="mt-1.5 flex items-baseline gap-2">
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
        </RouterLink>
      </div>

      <div
        data-testid="dashboard-acciones-rapidas"
        class="mt-5 flex flex-wrap items-center gap-2 border-t border-stone-200 pt-4"
      >
        <span class="mr-1 text-xs font-semibold uppercase tracking-wide text-stone-500">
          Acciones rápidas:
        </span>
        <RouterLink
          v-for="accion in ACCIONES_RAPIDAS"
          :key="accion.to"
          :to="accion.to"
          class="inline-flex items-center gap-1.5 rounded-lg border border-stone-200 bg-stone-50 px-3 py-1.5 text-xs font-medium text-stone-800 transition hover:border-amber-300 hover:bg-amber-50 hover:text-amber-900"
        >
          <component :is="accion.icon" :size="14" :stroke-width="1.75" aria-hidden="true" />
          <span>{{ accion.label }}</span>
        </RouterLink>
      </div>
    </section>

    <div
      v-if="store.loading && !hasData"
      data-testid="dashboard-loading"
      class="space-y-4 rounded-xl border border-stone-200 bg-white p-6 shadow-xs"
    >
      <div class="h-5 w-48 animate-pulse rounded bg-stone-200" />
      <div class="h-16 animate-pulse rounded-lg bg-stone-100" />
      <div class="h-24 animate-pulse rounded-lg bg-stone-100" />
    </div>

    <div
      v-else
      class="space-y-6 transition-opacity"
      :class="store.loading ? 'opacity-60' : 'opacity-100'"
    >
      <section
        data-testid="dashboard-alertas"
        aria-labelledby="heading-dashboard-alertas"
        class="rounded-xl border p-6 shadow-xs"
        :class="
          store.totalAlertasActivas > 0
            ? 'border-red-300 bg-red-50/40'
            : 'border-stone-200 bg-white'
        "
      >
        <div class="flex flex-wrap items-center justify-between gap-3">
          <div class="flex items-center gap-2">
            <h3 id="heading-dashboard-alertas" class="text-base font-semibold text-stone-900">
              Insumos por reponer
            </h3>
            <span
              class="inline-flex rounded-full px-2.5 py-0.5 text-xs font-semibold tabular-nums"
              :class="
                store.totalAlertasActivas > 0
                  ? 'bg-red-600 text-white'
                  : 'bg-emerald-100 text-emerald-800'
              "
            >
              {{ store.totalAlertasActivas }}
            </span>
          </div>

          <RouterLink
            to="/alertas"
            class="inline-flex items-center gap-1 rounded-lg border border-stone-300 bg-white px-3 py-1.5 text-xs font-medium text-stone-700 transition hover:bg-stone-100"
          >
            <span>Ver alertas</span>
            <ArrowRight :size="13" :stroke-width="1.75" aria-hidden="true" />
          </RouterLink>
        </div>

        <div
          v-if="store.totalAlertasActivas === 0"
          data-testid="dashboard-alertas-ok"
          class="mt-4 rounded-lg border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800"
        >
          Todo bien: todos los insumos tienen cantidad suficiente.
        </div>

        <div v-else class="mt-4 overflow-x-auto">
          <table data-testid="dashboard-alertas-table" class="w-full border-collapse text-left text-sm">
            <thead>
              <tr class="border-b border-red-200 text-xs font-semibold uppercase tracking-wide text-stone-600">
                <th class="py-2.5 pr-4">Insumo</th>
                <th class="px-3 py-2.5">Nivel</th>
                <th class="px-3 py-2.5 text-right">Actual</th>
                <th class="px-3 py-2.5 text-right">Mínimo</th>
                <th class="py-2.5 pl-3 text-right">Acción</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-red-100">
              <tr
                v-for="alerta in store.alertasActivas"
                :key="alerta.id"
                :data-testid="`dashboard-alerta-row-${alerta.id}`"
                class="bg-white/85"
              >
                <td class="py-2.5 pr-4">
                  <span class="font-medium text-stone-900">{{ alerta.insumoNombre }}</span>
                  <span class="ml-1.5 text-xs text-stone-500">({{ alerta.unidadMedida }})</span>
                </td>
                <td class="px-3 py-2.5">
                  <div class="flex items-center gap-2">
                    <div class="h-2 w-24 overflow-hidden rounded-full bg-red-100">
                      <div
                        :data-testid="`alerta-nivel-bar-${alerta.id}`"
                        class="h-full rounded-full bg-red-600 transition-all"
                        :style="{ width: `${getNivelPorcentaje(alerta)}%` }"
                      />
                    </div>
                    <span class="text-xs tabular-nums text-stone-600">
                      {{ getNivelPorcentaje(alerta) }}%
                    </span>
                  </div>
                </td>
                <td class="whitespace-nowrap px-3 py-2.5 text-right font-semibold tabular-nums text-red-700">
                  {{ formatCantidad(alerta.stockActual) }}
                </td>
                <td class="whitespace-nowrap px-3 py-2.5 text-right tabular-nums text-stone-700">
                  {{ formatCantidad(alerta.stockMinimo) }}
                </td>
                <td class="py-2.5 pl-3 text-right">
                  <RouterLink
                    :to="`/compras?insumoId=${alerta.insumoId}`"
                    :data-testid="`alerta-comprar-btn-${alerta.id}`"
                    class="inline-flex items-center gap-1 rounded-md bg-amber-600 px-2.5 py-1 text-xs font-medium text-white transition hover:bg-amber-700"
                  >
                    <ShoppingCart :size="12" :stroke-width="1.75" aria-hidden="true" />
                    <span>Comprar</span>
                  </RouterLink>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>

      <section
        data-testid="dashboard-saldos"
        aria-labelledby="heading-dashboard-saldos"
        class="rounded-xl border border-stone-200 bg-white p-6 shadow-xs"
      >
        <div class="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h3 id="heading-dashboard-saldos" class="text-base font-semibold text-stone-900">
              Inventario actual
            </h3>
            <p class="text-xs text-stone-500">
              Cantidades disponibles hoy en insumos, cervezas a granel y barriles llenos.
            </p>
          </div>
          <RouterLink
            to="/stock"
            class="inline-flex items-center gap-1 rounded-lg border border-stone-300 bg-white px-3 py-1.5 text-xs font-medium text-stone-700 transition hover:bg-stone-100"
          >
            <span>Ver inventario</span>
            <ArrowRight :size="13" :stroke-width="1.75" aria-hidden="true" />
          </RouterLink>
        </div>

        <div class="mt-5 grid grid-cols-1 gap-6 lg:grid-cols-3">
          <div data-testid="saldos-insumos" class="rounded-lg border border-stone-200 bg-stone-50/70 p-4">
            <div class="mb-3 flex items-center justify-between">
              <h4 class="text-sm font-semibold text-stone-900">Insumos</h4>
              <span class="text-xs tabular-nums text-stone-500">{{ store.saldos.insumos.length }}</span>
            </div>

            <div
              v-if="store.saldos.insumos.length === 0"
              data-testid="saldos-insumos-empty"
              class="rounded-md border border-dashed border-stone-200 bg-white py-6 text-center text-xs text-stone-500"
            >
              Sin insumos registrados.
            </div>

            <div v-else class="overflow-x-auto">
              <table class="w-full border-collapse text-left text-xs">
                <thead>
                  <tr class="border-b border-stone-200 font-semibold uppercase tracking-wide text-stone-500">
                    <th class="py-2 pr-2">Insumo</th>
                    <th class="px-2 py-2 text-right">Actual</th>
                    <th class="px-2 py-2 text-right">Mín.</th>
                    <th class="py-2 pl-2">Estado</th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-stone-200/70">
                  <tr v-for="insumo in store.saldos.insumos" :key="insumo.id">
                    <td class="py-2 pr-2 font-medium text-stone-900">
                      {{ insumo.nombre }}
                      <span class="text-stone-500">({{ insumo.unidadMedida }})</span>
                    </td>
                    <td class="whitespace-nowrap px-2 py-2 text-right font-semibold tabular-nums text-stone-900">
                      {{ formatCantidad(insumo.stockActual) }}
                    </td>
                    <td class="whitespace-nowrap px-2 py-2 text-right tabular-nums text-stone-600">
                      {{ formatCantidad(insumo.stockMinimo) }}
                    </td>
                    <td class="py-2 pl-2">
                      <span
                        class="inline-flex rounded-full px-2 py-0.5 text-[11px] font-semibold"
                        :class="
                          insumo.enAlerta
                            ? 'bg-red-100 text-red-800'
                            : 'bg-emerald-100 text-emerald-800'
                        "
                      >
                        {{ insumo.enAlerta ? 'Bajo mínimo' : 'Bien' }}
                      </span>
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>

          <div data-testid="saldos-cervezas" class="rounded-lg border border-stone-200 bg-stone-50/70 p-4">
            <div class="mb-3 flex items-center justify-between">
              <h4 class="text-sm font-semibold text-stone-900">Cervezas a granel</h4>
              <span class="text-xs tabular-nums text-stone-500">{{ store.saldos.cervezas.length }}</span>
            </div>

            <div
              v-if="store.saldos.cervezas.length === 0"
              data-testid="saldos-cervezas-empty"
              class="rounded-md border border-dashed border-stone-200 bg-white py-6 text-center text-xs text-stone-500"
            >
              Sin cervezas registradas.
            </div>

            <div v-else class="overflow-x-auto">
              <table class="w-full border-collapse text-left text-xs">
                <thead>
                  <tr class="border-b border-stone-200 font-semibold uppercase tracking-wide text-stone-500">
                    <th class="py-2 pr-2">Cerveza</th>
                    <th class="px-2 py-2">Estilo</th>
                    <th class="py-2 pl-2 text-right">Litros</th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-stone-200/70">
                  <tr v-for="cerveza in store.saldos.cervezas" :key="cerveza.id">
                    <td class="py-2 pr-2 font-medium text-stone-900">
                      {{ cerveza.nombre }}
                    </td>
                    <td class="px-2 py-2 text-stone-600">
                      {{ cerveza.estilo?.trim() ? cerveza.estilo : '—' }}
                    </td>
                    <td class="whitespace-nowrap py-2 pl-2 text-right font-semibold tabular-nums text-stone-900">
                      {{ formatCantidad(cerveza.stockLitros) }} L
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>

          <div data-testid="saldos-barriles" class="rounded-lg border border-stone-200 bg-stone-50/70 p-4">
            <div class="mb-3 flex items-center justify-between">
              <h4 class="text-sm font-semibold text-stone-900">Barriles llenos</h4>
              <span class="text-xs tabular-nums text-stone-500">{{ store.saldos.barriles.length }}</span>
            </div>

            <div
              v-if="store.saldos.barriles.length === 0"
              data-testid="saldos-barriles-empty"
              class="rounded-md border border-dashed border-stone-200 bg-white py-6 text-center text-xs text-stone-500"
            >
              Sin barriles llenos disponibles.
            </div>

            <div v-else class="overflow-x-auto">
              <table class="w-full border-collapse text-left text-xs">
                <thead>
                  <tr class="border-b border-stone-200 font-semibold uppercase tracking-wide text-stone-500">
                    <th class="py-2 pr-2">Cerveza</th>
                    <th class="px-2 py-2">Tamaño</th>
                    <th class="px-2 py-2 text-right">Llenos</th>
                    <th class="py-2 pl-2 text-right">Total litros</th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-stone-200/70">
                  <tr v-for="barril in store.saldos.barriles" :key="barril.id">
                    <td class="py-2 pr-2 font-medium text-stone-900">
                      {{ barril.cervezaNombre }}
                    </td>
                    <td class="px-2 py-2">
                      <span class="inline-flex rounded-full bg-amber-100 px-2 py-0.5 text-[11px] font-medium text-amber-800">
                        {{ barril.capacidadLitros }} L
                      </span>
                    </td>
                    <td class="whitespace-nowrap px-2 py-2 text-right font-semibold tabular-nums text-stone-900">
                      {{ barril.cantidadLlenos }}
                    </td>
                    <td class="whitespace-nowrap py-2 pl-2 text-right tabular-nums text-stone-700">
                      {{ formatCantidad(getLitrosEquivalentes(barril)) }} L
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>
        </div>
      </section>

      <section
        data-testid="dashboard-operaciones"
        aria-labelledby="heading-dashboard-operaciones"
        class="rounded-xl border border-stone-200 bg-white p-6 shadow-xs"
      >
        <div class="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h3 id="heading-dashboard-operaciones" class="text-base font-semibold text-stone-900">
              Últimos movimientos
            </h3>
            <p class="text-xs text-stone-500">
              Movimientos más recientes en tu inventario.
            </p>
          </div>
          <div class="flex flex-wrap items-center gap-2">
            <label
              for="dashboard-limite-operaciones"
              class="inline-flex items-center gap-1.5 text-xs font-medium text-stone-600"
            >
              <span>Mostrar:</span>
              <select
                id="dashboard-limite-operaciones"
                :value="store.limiteOperaciones"
                data-testid="limite-operaciones-select"
                :disabled="store.loading"
                class="rounded-lg border border-stone-300 bg-white px-2.5 py-1.5 text-xs font-medium text-stone-800 focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-200 disabled:opacity-60"
                @change="handleLimiteChange"
              >
                <option v-for="limite in LIMITES_OPERACIONES" :key="limite" :value="limite">
                  Últimos {{ limite }}
                </option>
              </select>
            </label>
            <RouterLink
              to="/kardex"
              class="inline-flex items-center gap-1 rounded-lg border border-stone-300 bg-white px-3 py-1.5 text-xs font-medium text-stone-700 transition hover:bg-stone-100"
            >
              <span>Ver todos</span>
              <ArrowRight :size="13" :stroke-width="1.75" aria-hidden="true" />
            </RouterLink>
          </div>
        </div>

        <div class="mt-4 overflow-x-auto">
          <div
            v-if="store.operacionesRecientes.length === 0"
            data-testid="operaciones-empty"
            class="rounded-lg border border-dashed border-stone-200 bg-stone-50 py-8 text-center text-sm text-stone-500"
          >
            Aún no hay movimientos registrados.
          </div>

          <table v-else data-testid="operaciones-table" class="w-full border-collapse text-left text-sm">
            <thead>
              <tr class="border-b border-stone-200 text-xs font-semibold uppercase tracking-wide text-stone-500">
                <th class="py-3 pr-4">Fecha</th>
                <th class="px-3 py-3">Movimiento</th>
                <th class="px-3 py-3">Operación</th>
                <th class="px-3 py-3">Producto</th>
                <th class="px-3 py-3 text-right">Cantidad</th>
                <th class="px-3 py-3 text-right">Quedó en</th>
                <th class="py-3 pl-3">Nota</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-stone-100">
              <tr
                v-for="mov in store.operacionesRecientes"
                :key="mov.id"
                :data-testid="`operacion-row-${mov.id}`"
                class="hover:bg-stone-50"
              >
                <td class="whitespace-nowrap py-3 pr-4 text-xs text-stone-600">
                  {{ formatFechaHora(mov.fecha) }}
                </td>
                <td class="px-3 py-3">
                  <span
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
                <td class="px-3 py-3 font-medium text-stone-900">
                  {{ formatItemKardex(mov) }}
                </td>
                <td class="whitespace-nowrap px-3 py-3 text-right tabular-nums text-stone-900">
                  {{ formatCantidad(mov.cantidad) }} {{ mov.unidadMedida }}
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
      </section>
    </div>
  </div>
</template>
