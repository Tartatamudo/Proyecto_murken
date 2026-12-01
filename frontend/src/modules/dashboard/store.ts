import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { ApiError } from '@/api/client'
import { useAlertasStore } from '@/modules/alertas/store'
import * as dashboardApi from './api'
import type { DashboardResumen, StockGlobal } from './types'

const EMPTY_SALDOS: StockGlobal = {
  insumos: [],
  cervezas: [],
  barriles: [],
}

export const useDashboardStore = defineStore('dashboard', () => {
  const resumen = ref<DashboardResumen | null>(null)
  const limiteOperaciones = ref<number>(10)
  const loading = ref(false)
  const error = ref<string | null>(null)

  const totalAlertasActivas = computed(() => resumen.value?.totalAlertasActivas ?? 0)
  const alertasActivas = computed(() => resumen.value?.alertasActivas ?? [])
  const saldos = computed<StockGlobal>(() => resumen.value?.saldos ?? EMPTY_SALDOS)
  const operacionesRecientes = computed(() => resumen.value?.operacionesRecientes ?? [])

  const totalLitrosGranel = computed(() =>
    saldos.value.cervezas.reduce((acc, item) => acc + Number(item.stockLitros || 0), 0),
  )

  const totalBarrilesLlenos = computed(() =>
    saldos.value.barriles.reduce((acc, item) => acc + Number(item.cantidadLlenos || 0), 0),
  )

  const totalLitrosEnBarriles = computed(() =>
    saldos.value.barriles.reduce(
      (acc, item) =>
        acc + Number(item.litrosEquivalentes ?? item.capacidadLitros * item.cantidadLlenos),
      0,
    ),
  )

  function extractErrorMessage(err: unknown, fallbackMessage: string): string {
    if (err instanceof ApiError) {
      return err.problem?.detail || err.problem?.title || err.message
    }
    if (err instanceof Error) {
      return err.message
    }
    return fallbackMessage
  }

  async function cargarDashboard(limite?: number): Promise<void> {
    if (limite !== undefined && Number.isFinite(limite)) {
      limiteOperaciones.value = limite
    }

    loading.value = true
    error.value = null
    try {
      const data = await dashboardApi.getDashboard(limiteOperaciones.value)
      resumen.value = data

      const alertasStore = useAlertasStore()
      alertasStore.totalActivas = data.totalAlertasActivas
      if (alertasStore.estadoFiltro === 'ACTIVA') {
        alertasStore.alertas = data.alertasActivas
      }
    } catch (err) {
      error.value = extractErrorMessage(err, 'No fue posible cargar el dashboard operativo')
    } finally {
      loading.value = false
    }
  }

  return {
    resumen,
    limiteOperaciones,
    loading,
    error,
    totalAlertasActivas,
    alertasActivas,
    saldos,
    operacionesRecientes,
    totalLitrosGranel,
    totalBarrilesLlenos,
    totalLitrosEnBarriles,
    cargarDashboard,
  }
})
