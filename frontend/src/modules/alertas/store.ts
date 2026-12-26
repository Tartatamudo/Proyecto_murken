import { defineStore } from 'pinia'
import { ref } from 'vue'
import { extractErrorMessage } from '@/utils/errors'
import * as alertasApi from './api'
import type { AlertaStock, FiltroEstadoAlerta } from './types'

export const useAlertasStore = defineStore('alertas', () => {
  const alertas = ref<AlertaStock[]>([])
  const totalActivas = ref(0)
  const estadoFiltro = ref<FiltroEstadoAlerta>('ACTIVA')
  const loading = ref(false)
  const error = ref<string | null>(null)

  function sincronizarDesdeDashboard(total: number, activas: AlertaStock[]): void {
    totalActivas.value = total
    if (estadoFiltro.value === 'ACTIVA') {
      alertas.value = activas
    }
  }

  async function cargarAlertas(estado?: FiltroEstadoAlerta): Promise<void> {
    if (estado !== undefined) {
      estadoFiltro.value = estado
    }
    loading.value = true
    error.value = null
    try {
      alertas.value = await alertasApi.listAlertas(estadoFiltro.value)
    } catch (err) {
      error.value = extractErrorMessage(err, 'No fue posible cargar las alertas')
    } finally {
      loading.value = false
    }
  }

  async function refrescarResumen(): Promise<void> {
    try {
      const resumen = await alertasApi.fetchAlertasResumen()
      totalActivas.value = resumen.totalActivas
    } catch {
      // Refresco silencioso en segundo plano: no contaminar alertasStore.error
    }
  }

  return {
    alertas,
    totalActivas,
    estadoFiltro,
    loading,
    error,
    sincronizarDesdeDashboard,
    cargarAlertas,
    refrescarResumen,
  }
})
