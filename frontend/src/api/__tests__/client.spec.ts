import { afterEach, describe, expect, it, vi } from 'vitest'
import {
  ApiError,
  apiRequest,
  isAbortError,
  resetAuthHandlers,
  setAuthTokenProvider,
  setUnauthorizedHandler,
} from '../client'

describe('apiRequest', () => {
  afterEach(() => {
    resetAuthHandlers()
    vi.restoreAllMocks()
  })

  it('preserves default Accept and Content-Type headers when init.headers is passed', async () => {
    const fetchSpy = vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      new Response(JSON.stringify({ ok: true }), {
        status: 200,
        headers: { 'content-type': 'application/json' },
      }),
    )

    const result = await apiRequest<{ ok: boolean }>('/insumos', {
      method: 'POST',
      body: JSON.stringify({ nombre: 'Malta' }),
      headers: { 'X-Trace-Id': 'abc-123' },
    })

    expect(result).toEqual({ ok: true })
    expect(fetchSpy).toHaveBeenCalledWith(
      '/api/insumos',
      expect.objectContaining({
        method: 'POST',
        headers: {
          Accept: 'application/json',
          'Content-Type': 'application/json',
          'X-Trace-Id': 'abc-123',
        },
      }),
    )
  })

  it('handles 204 No Content and empty JSON bodies without throwing SyntaxError', async () => {
    vi.spyOn(globalThis, 'fetch')
      .mockResolvedValueOnce(new Response(null, { status: 204 }))
      .mockResolvedValueOnce(
        new Response('', {
          status: 200,
          headers: { 'content-type': 'application/json' },
        }),
      )

    const r1 = await apiRequest<void>('/test-204')
    const r2 = await apiRequest<undefined>('/test-empty-json')

    expect(r1).toBeUndefined()
    expect(r2).toBeUndefined()
  })

  it('handles invalid JSON gracefully without throwing raw SyntaxError', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      new Response('{not-json', {
        status: 500,
        headers: { 'content-type': 'application/problem+json' },
      }),
    )

    await expect(apiRequest('/broken')).rejects.toMatchObject({
      name: 'ApiError',
      status: 500,
      message: 'Error HTTP 500',
    })
  })

  it('normalizes network TypeError into readable Spanish ApiError', async () => {
    vi.spyOn(globalThis, 'fetch').mockRejectedValue(new TypeError('Failed to fetch'))

    await expect(apiRequest('/insumos')).rejects.toSatisfy((err: unknown) => {
      return (
        err instanceof ApiError &&
        err.status === 0 &&
        err.message.includes('No fue posible conectar')
      )
    })
  })

  it('propagates external AbortError and converts internal timeout to ApiError', async () => {
    const controller = new AbortController()
    controller.abort()

    await expect(apiRequest('/stock', { signal: controller.signal })).rejects.toSatisfy(
      (err: unknown) => isAbortError(err),
    )

    vi.spyOn(globalThis, 'fetch').mockImplementation((_url, init) => {
      return new Promise((_resolve, reject) => {
        init?.signal?.addEventListener('abort', () => {
          const abortErr = new Error('Aborted')
          abortErr.name = 'AbortError'
          reject(abortErr)
        })
      })
    })

    await expect(apiRequest('/stock', { timeoutMs: 10 })).rejects.toMatchObject({
      name: 'ApiError',
      status: 0,
      message: 'La solicitud tardó demasiado. Intenta nuevamente.',
    })
  })

  it('injects Authorization Basic header when token provider returns a token', async () => {
    setAuthTokenProvider(() => 'b3BlcmFkb3I6c2VjcmV0bw==')
    const fetchSpy = vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      new Response(JSON.stringify({ totalActivas: 0 }), {
        status: 200,
        headers: { 'content-type': 'application/json' },
      }),
    )

    await apiRequest('/alertas/resumen')

    expect(fetchSpy).toHaveBeenCalledWith(
      '/api/alertas/resumen',
      expect.objectContaining({
        headers: {
          Accept: 'application/json',
          Authorization: 'Basic b3BlcmFkb3I6c2VjcmV0bw==',
        },
      }),
    )
  })

  it('preserves explicit Authorization header from caller even in lowercase', async () => {
    setAuthTokenProvider(() => 'token-del-store')
    const fetchSpy = vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      new Response(JSON.stringify({ totalActivas: 1 }), {
        status: 200,
        headers: { 'content-type': 'application/json' },
      }),
    )

    await apiRequest('/alertas/resumen', {
      headers: {
        authorization: 'Basic token-explicito',
      },
    })

    expect(fetchSpy).toHaveBeenCalledWith(
      '/api/alertas/resumen',
      expect.objectContaining({
        headers: {
          Accept: 'application/json',
          authorization: 'Basic token-explicito',
        },
      }),
    )
  })

  it('triggers unauthorized handler on 401 and skips it when skipUnauthorizedHandler is true', async () => {
    const onUnauthorized = vi.fn()
    setUnauthorizedHandler(onUnauthorized)

    vi.spyOn(globalThis, 'fetch')
      .mockResolvedValueOnce(
        new Response(JSON.stringify({ status: 401 }), {
          status: 401,
          headers: { 'content-type': 'application/problem+json' },
        }),
      )
      .mockResolvedValueOnce(
        new Response(JSON.stringify({ status: 401 }), {
          status: 401,
          headers: { 'content-type': 'application/problem+json' },
        }),
      )

    await expect(apiRequest('/insumos')).rejects.toMatchObject({
      name: 'ApiError',
      status: 401,
      message: 'Sesión no autorizada o credenciales inválidas.',
    })
    expect(onUnauthorized).toHaveBeenCalledTimes(1)

    await expect(
      apiRequest('/alertas/resumen', { skipUnauthorizedHandler: true }),
    ).rejects.toMatchObject({
      name: 'ApiError',
      status: 401,
      message: 'Sesión no autorizada o credenciales inválidas.',
    })
    expect(onUnauthorized).toHaveBeenCalledTimes(1)
  })
})
