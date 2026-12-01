<script setup lang="ts">
import { onMounted } from 'vue'
import { RouterLink } from 'vue-router'
import { RefreshCw, ShoppingCart } from 'lucide-vue-next'
import { formatCantidad, formatEstadoOperacion, formatFechaHora } from '@/utils/formatters'
import { useAlertasStore } from '../store'
import { ESTADOS_ALERTA_FILTRO, type AlertaStock, type FiltroEstadoAlerta } from '../types'

const store = useAlertasStore()

const FILTRO_LABELS: Record<FiltroEstadoAlerta, string> = {
  ACTIVA: 'Activas',
  RESUELTA: 'Resueltas',
  TODAS: 'Todas',
}

function formatResueltaEn(alerta: AlertaStock): string {
  if (alerta.estado === 'ACTIVA' || !alerta.resueltaEn) {
    return '—'
  }
  return formatFechaHora(alerta.resueltaEn)
}

function handleFilterChange(estado: FiltroEstadoAlerta): void {
  void store.cargarAlertas(estado)
}

function handleRefresh(): void {
  void store.cargarAlertas()
  void store.refrescarResumen()
}

onMounted(() => {
  void store.cargarAlertas()
  void store.refrescarResumen()
})
</script>

<template>
  <div class="space-y-6">
    <section class="rounded-xl border border-stone-200 bg-white p-6 shadow-xs">
      <div class="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h2 class="text-lg font-semibold text-stone-900">Alertas de inventario</h2>
          <p class="text-sm text-stone-500">
            Avisos automáticos cuando un insumo baja de su mínimo. Se marcan como resueltas al reponer.
          </p>
        </div>

        <div class="flex items-center gap-2">
          <button
            type="button"
            data-testid="refresh-alertas-btn"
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
            <span>Actualizar</span>
          </button>
        </div>
      </div>

      <div class="mt-5 flex flex-wrap items-center justify-between gap-3">
        <div
          class="inline-flex rounded-lg border border-stone-200 bg-stone-100 p-1"
          role="group"
          aria-label="Filtrar alertas por estado"
        >
          <button
            v-for="estado in ESTADOS_ALERTA_FILTRO"
            :key="estado"
            type="button"
            :data-testid="`filter-${estado}`"
            :aria-pressed="store.estadoFiltro === estado"
            class="rounded-md px-3 py-1.5 text-xs font-medium transition"
            :class="
              store.estadoFiltro === estado
                ? 'bg-white text-stone-900 shadow-xs'
                : 'text-stone-600 hover:text-stone-900'
            "
            @click="handleFilterChange(estado)"
          >
            {{ FILTRO_LABELS[estado] }}
          </button>
        </div>

        <p data-testid="resumen-activas" class="text-xs text-stone-600">
          Alertas activas:
          <span class="font-semibold tabular-nums text-stone-900">{{ store.totalActivas }}</span>
        </p>
      </div>

      <p
        v-if="store.error"
        data-testid="page-error"
        class="mt-4 rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700"
      >
        {{ store.error }}
      </p>

      <div class="mt-5">
        <div
          v-if="store.loading && store.alertas.length === 0"
          data-testid="alertas-loading"
          class="space-y-2 py-2"
        >
          <div class="h-10 animate-pulse rounded-lg bg-stone-100" />
          <div class="h-10 animate-pulse rounded-lg bg-stone-100" />
        </div>

        <div
          v-else-if="store.alertas.length === 0"
          data-testid="alertas-empty"
          class="rounded-lg border border-dashed border-stone-200 bg-stone-50 py-10 text-center text-sm text-stone-500"
        >
          No se encontraron alertas con el filtro seleccionado.
        </div>

        <template v-else>
          <!-- Mobile compact cards (B5) -->
          <div
            class="space-y-3 md:hidden"
            :class="store.loading ? 'opacity-60' : 'opacity-100'"
          >
            <div
              v-for="alerta in store.alertas"
              :key="`card-${alerta.id}`"
              :data-testid="`alerta-card-${alerta.id}`"
              class="rounded-xl border border-stone-200 bg-stone-50/70 p-4"
            >
              <div class="flex items-start justify-between gap-2">
                <div>
                  <p class="font-semibold text-stone-900">{{ alerta.insumoNombre }}</p>
                  <span
                    v-if="!alerta.insumoActivo"
                    class="mt-1 inline-flex rounded-full bg-stone-200 px-2 py-0.5 text-[11px] font-medium text-stone-700"
                  >
                    Insumo inactivo
                  </span>
                </div>
                <span
                  class="inline-flex rounded-full px-2.5 py-0.5 text-xs font-semibold"
                  :class="
                    alerta.estado === 'ACTIVA'
                      ? 'bg-red-100 text-red-800'
                      : 'bg-emerald-100 text-emerald-800'
                  "
                >
                  {{ formatEstadoOperacion(alerta.estado) }}
                </span>
              </div>

              <div class="mt-3 grid grid-cols-2 gap-2 text-xs text-stone-600">
                <div>
                  <span class="block text-stone-400">Stock actual</span>
                  <span class="font-semibold tabular-nums text-stone-900">
                    {{ formatCantidad(alerta.stockActual) }} {{ alerta.unidadMedida }}
                  </span>
                </div>
                <div>
                  <span class="block text-stone-400">Mínimo</span>
                  <span class="font-medium tabular-nums text-stone-700">
                    {{ formatCantidad(alerta.stockMinimo) }} {{ alerta.unidadMedida }}
                  </span>
                </div>
                <div>
                  <span class="block text-stone-400">Aviso</span>
                  <span>{{ formatFechaHora(alerta.creadaEn) }}</span>
                </div>
                <div>
                  <span class="block text-stone-400">Cierre</span>
                  <span>{{ formatResueltaEn(alerta) }}</span>
                </div>
              </div>

              <div v-if="alerta.estado === 'ACTIVA'" class="mt-3 pt-2 border-t border-stone-200/80">
                <RouterLink
                  :to="`/compras?insumoId=${alerta.insumoId}`"
                  class="inline-flex w-full items-center justify-center gap-1.5 rounded-lg bg-amber-600 px-3 py-2 text-xs font-semibold text-white transition-colors hover:bg-amber-700"
                >
                  <ShoppingCart class="h-3.5 w-3.5" />
                  Comprar insumo
                </RouterLink>
              </div>
            </div>
          </div>

          <!-- Desktop table -->
          <div class="hidden overflow-x-auto md:block">
            <table
              data-testid="alertas-table"
              class="w-full border-collapse text-left text-sm transition-opacity"
              :class="store.loading ? 'opacity-60' : 'opacity-100'"
            >
              <thead>
                <tr class="border-b border-stone-200 text-xs font-semibold uppercase tracking-wide text-stone-500">
                  <th class="py-3 pr-4">Insumo</th>
                  <th class="px-3 py-3">Unidad</th>
                  <th class="px-3 py-3">Estado</th>
                  <th class="px-3 py-3 text-right">Cantidad actual</th>
                  <th class="px-3 py-3 text-right">Mínimo</th>
                  <th class="px-3 py-3">Fecha aviso</th>
                  <th class="px-3 py-3">Fecha cierre</th>
                  <th class="py-3 pl-3 text-right">Acción</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-stone-100">
                <tr
                  v-for="alerta in store.alertas"
                  :key="alerta.id"
                  :data-testid="`alerta-row-${alerta.id}`"
                  class="hover:bg-stone-50"
                >
                  <td class="py-3 pr-4">
                    <div class="flex flex-wrap items-center gap-2">
                      <span class="font-medium text-stone-900">{{ alerta.insumoNombre }}</span>
                      <span
                        v-if="!alerta.insumoActivo"
                        :data-testid="`insumo-inactivo-badge-${alerta.id}`"
                        class="inline-flex rounded-full bg-stone-200 px-2 py-0.5 text-xs font-medium text-stone-700"
                      >
                        Insumo inactivo
                      </span>
                    </div>
                  </td>
                  <td class="px-3 py-3 text-stone-600">
                    {{ alerta.unidadMedida }}
                  </td>
                  <td class="px-3 py-3">
                    <span
                      :data-testid="`estado-badge-${alerta.id}`"
                      class="inline-flex rounded-full px-2.5 py-0.5 text-xs font-semibold"
                      :class="
                        alerta.estado === 'ACTIVA'
                          ? 'bg-red-100 text-red-800'
                          : 'bg-emerald-100 text-emerald-800'
                      "
                    >
                      {{ formatEstadoOperacion(alerta.estado) }}
                    </span>
                  </td>
                  <td class="whitespace-nowrap px-3 py-3 text-right tabular-nums text-stone-900">
                    <div class="font-medium">{{ formatCantidad(alerta.stockActual) }}</div>
                    <div class="text-xs text-stone-500">
                      Al avisar: {{ formatCantidad(alerta.stockActualMomento) }}
                    </div>
                  </td>
                  <td class="whitespace-nowrap px-3 py-3 text-right tabular-nums text-stone-700">
                    <div>{{ formatCantidad(alerta.stockMinimo) }}</div>
                    <div class="text-xs text-stone-500">
                      Al avisar: {{ formatCantidad(alerta.stockMinimoMomento) }}
                    </div>
                  </td>
                  <td class="whitespace-nowrap px-3 py-3 text-xs text-stone-600">
                    {{ formatFechaHora(alerta.creadaEn) }}
                  </td>
                  <td class="whitespace-nowrap px-3 py-3 text-xs text-stone-600">
                    {{ formatResueltaEn(alerta) }}
                  </td>
                  <td class="whitespace-nowrap py-3 pl-3 text-right">
                    <RouterLink
                      v-if="alerta.estado === 'ACTIVA'"
                      :to="`/compras?insumoId=${alerta.insumoId}`"
                      :data-testid="`alerta-comprar-btn-${alerta.id}`"
                      class="inline-flex items-center gap-1.5 rounded-lg bg-amber-600 px-2.5 py-1.5 text-xs font-semibold text-white transition-colors hover:bg-amber-700"
                    >
                      <ShoppingCart class="h-3.5 w-3.5" />
                      Comprar
                    </RouterLink>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </template>
      </div>
    </section>
  </div>
</template>
