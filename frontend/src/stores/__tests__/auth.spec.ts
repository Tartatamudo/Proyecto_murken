import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import {
  AUTH_TOKEN_STORAGE_KEY,
  AUTH_USER_STORAGE_KEY,
  encodeBasicToken,
  UNAUTHORIZED_MESSAGE,
  useAuthStore,
} from '../auth'

function decodeUtf8Base64(token: string): string {
  const binary = atob(token)
  const bytes = Uint8Array.from(binary, (char) => char.charCodeAt(0))
  return new TextDecoder().decode(bytes)
}

describe('useAuthStore', () => {
  beforeEach(() => {
    sessionStorage.clear()
    setActivePinia(createPinia())
    vi.restoreAllMocks()
  })

  afterEach(() => {
    sessionStorage.clear()
  })

  it('encodes UTF-8 credentials including ñ and accents safely to Base64', () => {
    const token = encodeBasicToken('operador_ñ', 'cláve!éíóú')

    expect(token).toBeTruthy()
    expect(decodeUtf8Base64(token)).toBe('operador_ñ:cláve!éíóú')
  })

  it('authenticates against GET /api/alertas/resumen and stores session in sessionStorage', async () => {
    const expectedToken = encodeBasicToken('operador_ñ', 'sécure-123')
    const fetchSpy = vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      new Response(JSON.stringify({ totalActivas: 2 }), {
        status: 200,
        headers: { 'content-type': 'application/json' },
      }),
    )

    const store = useAuthStore()
    const ok = await store.login('  operador_ñ  ', 'sécure-123')

    expect(ok).toBe(true)
    expect(store.isAuthenticated).toBe(true)
    expect(store.username).toBe('operador_ñ')
    expect(store.authError).toBeNull()
    expect(sessionStorage.getItem(AUTH_TOKEN_STORAGE_KEY)).toBe(expectedToken)
    expect(sessionStorage.getItem(AUTH_USER_STORAGE_KEY)).toBe('operador_ñ')
    expect(fetchSpy).toHaveBeenCalledWith(
      '/api/alertas/resumen',
      expect.objectContaining({
        headers: expect.objectContaining({
          Authorization: `Basic ${expectedToken}`,
        }),
      }),
    )
  })

  it('rejects 401 credentials without persisting anything in sessionStorage', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      new Response(JSON.stringify({ status: 401, detail: 'Unauthorized' }), {
        status: 401,
        headers: { 'content-type': 'application/problem+json' },
      }),
    )

    const store = useAuthStore()
    const ok = await store.login('operador', 'mala-clave')

    expect(ok).toBe(false)
    expect(store.isAuthenticated).toBe(false)
    expect(store.username).toBeNull()
    expect(store.token).toBeNull()
    expect(store.authError).toBe(UNAUTHORIZED_MESSAGE)
    expect(sessionStorage.getItem(AUTH_TOKEN_STORAGE_KEY)).toBeNull()
    expect(sessionStorage.getItem(AUTH_USER_STORAGE_KEY)).toBeNull()
  })

  it('clears state and sessionStorage on logout and handleUnauthorized', () => {
    sessionStorage.setItem(AUTH_TOKEN_STORAGE_KEY, encodeBasicToken('operador', 'secreto'))
    sessionStorage.setItem(AUTH_USER_STORAGE_KEY, 'operador')

    const store = useAuthStore()
    expect(store.isAuthenticated).toBe(true)
    expect(store.username).toBe('operador')

    store.logout()
    expect(store.isAuthenticated).toBe(false)
    expect(store.username).toBeNull()
    expect(store.authError).toBeNull()
    expect(sessionStorage.getItem(AUTH_TOKEN_STORAGE_KEY)).toBeNull()
    expect(sessionStorage.getItem(AUTH_USER_STORAGE_KEY)).toBeNull()

    sessionStorage.setItem(AUTH_TOKEN_STORAGE_KEY, encodeBasicToken('operador', 'secreto'))
    sessionStorage.setItem(AUTH_USER_STORAGE_KEY, 'operador')
    setActivePinia(createPinia())
    const restored = useAuthStore()
    expect(restored.isAuthenticated).toBe(true)

    restored.handleUnauthorized()
    expect(restored.isAuthenticated).toBe(false)
    expect(restored.username).toBeNull()
    expect(restored.authError).toBe(UNAUTHORIZED_MESSAGE)
    expect(sessionStorage.getItem(AUTH_TOKEN_STORAGE_KEY)).toBeNull()
    expect(sessionStorage.getItem(AUTH_USER_STORAGE_KEY)).toBeNull()
  })
})
