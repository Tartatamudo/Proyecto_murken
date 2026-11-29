<script setup lang="ts">
import { onMounted } from 'vue'
import { useSystemStore } from '@/stores/system'

interface PlannedModule {
  name: string
  summary: string
}

const plannedModules: PlannedModule[] = [
  { name: 'Insumos', summary: 'Nombre, unidad de medida cerrada (kg, g, L, mL, unidad) y stock mínimo.' },
  { name: 'Cervezas', summary: 'Catálogo de cervezas a granel en litros.' },
  { name: 'Compras', summary: 'Registrar insumo, cantidad, costo unitario y total. Soporta anulación.' },
  { name: 'Ventas', summary: 'Venta de cerveza a granel (litros) o barriles llenos (20/30/50 L). Soporta anulación.' },
  { name: 'Recetas', summary: 'Cerveza, insumos con cantidades y litros que rinde.' },
  { name: 'Producción', summary: 'Botón «Preparar» atómico desde la receta con validación de faltantes.' },
  { name: 'Barriles', summary: 'Stock de barriles llenos (20/30/50 L) y embarrilado atómico desde granel.' },
  { name: 'Stock', summary: 'Saldo global único de insumos, cervezas a granel y barriles llenos.' },
  { name: 'Kardex / movimientos', summary: 'Entradas y salidas de compras, ventas, producción y embarrilados.' },
  { name: 'Alertas', summary: 'Aviso activo cuando un insumo llega o baja de su mínimo.' },
  { name: 'Dashboard', summary: 'Avisos activos, saldos globales y operaciones recientes.' },
]

const systemStore = useSystemStore()

onMounted(() => {
  void systemStore.checkBackend()
})
</script>

<template>
  <div class="space-y-8">
    <section class="rounded-xl border border-stone-200 bg-white p-6 shadow-xs">
      <div class="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h2 class="text-base font-semibold text-stone-900">Estado de conexión</h2>
          <p class="text-sm text-stone-500">
            Comunicación en tiempo real entre Vue 3, Spring Boot y PostgreSQL.
          </p>
        </div>

        <button
          type="button"
          :disabled="systemStore.loading"
          class="rounded-lg bg-amber-600 px-4 py-2 text-sm font-medium text-white transition hover:bg-amber-700 disabled:cursor-not-allowed disabled:opacity-60"
          @click="systemStore.checkBackend()"
        >
          {{ systemStore.loading ? 'Comprobando...' : 'Comprobar conexión' }}
        </button>
      </div>

      <div class="mt-5 grid gap-4 sm:grid-cols-3">
        <div class="rounded-lg border border-stone-200 bg-stone-50 p-4">
          <p class="text-xs font-medium uppercase tracking-wide text-stone-500">Backend</p>
          <p class="mt-1 text-lg font-semibold" data-testid="backend-status">
            {{ systemStore.health?.status ?? (systemStore.error ? 'DOWN' : '...') }}
          </p>
          <p class="mt-0.5 text-xs text-stone-500">
            {{ systemStore.health?.service ?? 'murken-erp-backend' }}
          </p>
        </div>

        <div class="rounded-lg border border-stone-200 bg-stone-50 p-4">
          <p class="text-xs font-medium uppercase tracking-wide text-stone-500">Base de datos</p>
          <p class="mt-1 text-lg font-semibold" data-testid="database-status">
            {{ systemStore.health?.database ?? (systemStore.error ? 'DOWN' : '...') }}
          </p>
          <p class="mt-0.5 text-xs text-stone-500">PostgreSQL 17 + Flyway</p>
        </div>

        <div class="rounded-lg border border-stone-200 bg-stone-50 p-4">
          <p class="text-xs font-medium uppercase tracking-wide text-stone-500">Versión API</p>
          <p class="mt-1 text-lg font-semibold">
            {{ systemStore.health?.version ?? '—' }}
          </p>
          <p class="mt-0.5 text-xs text-stone-500">Proxy /api → :8080</p>
        </div>
      </div>

      <p
        v-if="systemStore.error"
        class="mt-4 rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700"
      >
        {{ systemStore.error }}
      </p>
    </section>

    <section class="rounded-xl border border-stone-200 bg-white p-6 shadow-xs">
      <div class="mb-4">
        <h2 class="text-base font-semibold text-stone-900">Módulos del alcance (11)</h2>
        <p class="text-sm text-stone-500">
          Arquitectura modular guiada mediante OpenSpec sobre esta base.
        </p>
      </div>

      <div class="grid gap-3 sm:grid-cols-2">
        <div
          v-for="(mod, idx) in plannedModules"
          :key="mod.name"
          class="flex items-start justify-between gap-3 rounded-lg border border-stone-200 p-4"
        >
          <div>
            <p class="text-sm font-semibold text-stone-900">{{ idx + 1 }}. {{ mod.name }}</p>
            <p class="mt-1 text-xs text-stone-600">{{ mod.summary }}</p>
          </div>
          <span class="shrink-0 rounded-md bg-stone-100 px-2.5 py-1 text-xs font-medium text-stone-600">
            Por implementar
          </span>
        </div>
      </div>
    </section>
  </div>
</template>
