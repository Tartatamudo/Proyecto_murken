<script setup lang="ts">
import { onMounted } from 'vue'
import { RefreshCw } from 'lucide-vue-next'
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

      <div class="mt-5 overflow-x-auto">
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

        <table
          v-else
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
              <th class="py-3 pl-3">Fecha cierre</th>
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
              <td class="whitespace-nowrap py-3 pl-3 text-xs text-stone-600">
                {{ formatResueltaEn(alerta) }}
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>
  </div>
</template>
