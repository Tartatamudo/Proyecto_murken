import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { ApiError, apiRequest } from '@/api/client'
import { extractErrorMessage } from '@/utils/errors'

export const AUTH_TOKEN_STORAGE_KEY = 'murken.auth.token'
export const AUTH_USER_STORAGE_KEY = 'murken.auth.username'
export const UNAUTHORIZED_MESSAGE = 'Sesión no autorizada o credenciales inválidas.'

export function encodeBasicToken(username: string, password: string): string {
  const bytes = new TextEncoder().encode(`${username}:${password}`)
  const binary = Array.from(bytes, (byte) => String.fromCharCode(byte)).join('')
  return btoa(binary)
}

function readSessionValue(key: string): string | null {
  if (typeof window === 'undefined' || typeof sessionStorage === 'undefined') {
    return null
  }
  try {
    return sessionStorage.getItem(key)
  } catch {
    return null
  }
}

function writeSessionValue(key: string, value: string): void {
  if (typeof window === 'undefined' || typeof sessionStorage === 'undefined') {
    return
  }
  try {
    sessionStorage.setItem(key, value)
  } catch {
    // Almacenamiento de sesión no disponible en este entorno
  }
}

function removeSessionValue(key: string): void {
  if (typeof window === 'undefined' || typeof sessionStorage === 'undefined') {
    return
  }
  try {
    sessionStorage.removeItem(key)
  } catch {
    // Almacenamiento de sesión no disponible en este entorno
  }
}

function loadInitialSession(): { token: string | null; username: string | null } {
  const storedToken = readSessionValue(AUTH_TOKEN_STORAGE_KEY)
  const storedUsername = readSessionValue(AUTH_USER_STORAGE_KEY)

  if (storedToken && storedUsername) {
    return { token: storedToken, username: storedUsername }
  }

  removeSessionValue(AUTH_TOKEN_STORAGE_KEY)
  removeSessionValue(AUTH_USER_STORAGE_KEY)
  return { token: null, username: null }
}

export const useAuthStore = defineStore('auth', () => {
  const initialSession = loadInitialSession()

  const token = ref<string | null>(initialSession.token)
  const username = ref<string | null>(initialSession.username)
  const authError = ref<string | null>(null)
  const submitting = ref(false)

  const isAuthenticated = computed(() => Boolean(token.value && username.value))

  function clearStoredCredentials(): void {
    token.value = null
    username.value = null
    removeSessionValue(AUTH_TOKEN_STORAGE_KEY)
    removeSessionValue(AUTH_USER_STORAGE_KEY)
  }

  function getBasicToken(): string | null {
    return token.value
  }

  async function login(inputUsername: string, password: string): Promise<boolean> {
    if (submitting.value) {
      return false
    }

    const trimmedUser = inputUsername.trim()
    if (!trimmedUser || !password) {
      authError.value = 'Ingresa usuario y contraseña.'
      return false
    }

    submitting.value = true
    authError.value = null

    try {
      const candidateToken = encodeBasicToken(trimmedUser, password)
      await apiRequest<{ totalActivas: number }>('/alertas/resumen', {
        headers: {
          Authorization: `Basic ${candidateToken}`,
        },
        skipUnauthorizedHandler: true,
      })

      token.value = candidateToken
      username.value = trimmedUser
      writeSessionValue(AUTH_TOKEN_STORAGE_KEY, candidateToken)
      writeSessionValue(AUTH_USER_STORAGE_KEY, trimmedUser)
      authError.value = null
      return true
    } catch (err) {
      clearStoredCredentials()
      if (err instanceof ApiError && err.status === 401) {
        authError.value = UNAUTHORIZED_MESSAGE
      } else {
        authError.value = extractErrorMessage(
          err,
          'No fue posible iniciar sesión. Intenta nuevamente.',
        )
      }
      return false
    } finally {
      submitting.value = false
    }
  }

  function logout(): void {
    clearStoredCredentials()
    authError.value = null
  }

  function handleUnauthorized(message = UNAUTHORIZED_MESSAGE): void {
    clearStoredCredentials()
    authError.value = message
  }

  function clearError(): void {
    authError.value = null
  }

  return {
    token,
    username,
    authError,
    submitting,
    isAuthenticated,
    getBasicToken,
    login,
    logout,
    handleUnauthorized,
    clearError,
  }
})
