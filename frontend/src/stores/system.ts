import { defineStore } from 'pinia'
import { ref } from 'vue'
import { fetchHealth, type HealthStatus } from '@/api/health'

export const useSystemStore = defineStore('system', () => {
  const health = ref<HealthStatus | null>(null)
  const loading = ref(false)
  const error = ref<string | null>(null)

  async function checkBackend(): Promise<void> {
    loading.value = true
    error.value = null
    try {
      health.value = await fetchHealth()
    } catch (err) {
      health.value = null
      error.value = err instanceof Error ? err.message : 'No fue posible conectar con el backend'
    } finally {
      loading.value = false
    }
  }

  return {
    health,
    loading,
    error,
    checkBackend,
  }
})
