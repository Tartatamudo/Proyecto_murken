import { ref } from 'vue'
import { defineStore } from 'pinia'
import { apiRequest, ApiError } from '@/api/client'

export interface AuthStatusResponse {
  authEnabled: boolean
  authenticated: boolean
  username: string | null
}

export const useAuthStore = defineStore('auth', () => {
  const authEnabled = ref(false)
  const authenticated = ref(false)
  const username = ref<string | null>(null)
  const loading = ref(false)
  const error = ref<string | null>(null)
  const checked = ref(false)

  async function checkSession(): Promise<void> {
    loading.value = true
    error.value = null
    try {
      const data = await apiRequest<AuthStatusResponse>('/auth/me')
      if (data && typeof data.authEnabled === 'boolean') {
        authEnabled.value = data.authEnabled
        authenticated.value = data.authenticated
        username.value = data.username
      }
    } catch {
      authEnabled.value = false
      authenticated.value = false
    } finally {
      loading.value = false
      checked.value = true
    }
  }

  async function login(user: string, pass: string): Promise<boolean> {
    loading.value = true
    error.value = null
    try {
      const data = await apiRequest<AuthStatusResponse>('/auth/login', {
        method: 'POST',
        body: JSON.stringify({ username: user, password: pass }),
      })
      authEnabled.value = data.authEnabled
      authenticated.value = data.authenticated
      username.value = data.username
      return data.authenticated
    } catch (err) {
      if (err instanceof ApiError) {
        error.value = err.message
      } else {
        error.value = 'No fue posible iniciar sesión. Intenta nuevamente.'
      }
      return false
    } finally {
      loading.value = false
    }
  }

  async function logout(): Promise<void> {
    loading.value = true
    try {
      await apiRequest<void>('/auth/logout', { method: 'POST' })
    } catch {
      // Ignorar error de red al cerrar sesión local
    } finally {
      authenticated.value = false
      username.value = null
      loading.value = false
    }
  }

  return {
    authEnabled,
    authenticated,
    username,
    loading,
    error,
    checked,
    checkSession,
    login,
    logout,
  }
})
