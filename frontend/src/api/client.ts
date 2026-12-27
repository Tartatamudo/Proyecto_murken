export interface FaltanteProblemItem {
  insumoId: number
  nombre: string
  unidadMedida: string
  requerido: number
  disponible: number
  faltante: number
}

export interface ProblemDetail<TExtra extends object = Record<string, unknown>> {
  title?: string
  status?: number
  detail?: string
  errors?: Record<string, string>
  faltantes?: FaltanteProblemItem[]
  extensions?: TExtra
}

export class ApiError<TExtra extends object = Record<string, unknown>> extends Error {
  readonly status: number
  readonly problem?: ProblemDetail<TExtra> & Partial<TExtra>

  constructor(
    message: string,
    status: number,
    problem?: ProblemDetail<TExtra> & Partial<TExtra>,
  ) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.problem = problem
  }
}

export interface ApiRequestOptions extends RequestInit {
  timeoutMs?: number
  skipUnauthorizedHandler?: boolean
}

const UNAUTHORIZED_MESSAGE = 'Sesión no autorizada o credenciales inválidas.'

let authTokenProvider: (() => string | null) | null = null
let unauthorizedHandler: (() => void) | null = null

export function setAuthTokenProvider(provider: (() => string | null) | null): void {
  authTokenProvider = provider
}

export function setUnauthorizedHandler(handler: (() => void) | null): void {
  unauthorizedHandler = handler
}

export function resetAuthHandlers(): void {
  authTokenProvider = null
  unauthorizedHandler = null
}

export function isAbortError(err: unknown): boolean {
  return (
    (err instanceof DOMException && err.name === 'AbortError') ||
    (err instanceof Error && err.name === 'AbortError')
  )
}

function createAbortError(message = 'Solicitud cancelada'): Error {
  const err = new Error(message)
  err.name = 'AbortError'
  return err
}

function normalizeHeaders(headers?: HeadersInit): Record<string, string> {
  if (!headers) {
    return {}
  }
  if (headers instanceof Headers) {
    const record: Record<string, string> = {}
    headers.forEach((value, key) => {
      record[key] = value
    })
    return record
  }
  if (Array.isArray(headers)) {
    const record: Record<string, string> = {}
    for (const [key, value] of headers) {
      record[key] = value
    }
    return record
  }
  return { ...headers }
}

export async function apiRequest<T, TExtra extends object = Record<string, unknown>>(
  path: string,
  init?: ApiRequestOptions,
): Promise<T> {
  const normalizedPath = path.startsWith('/') ? path : `/${path}`
  const {
    headers: initHeaders,
    signal: externalSignal,
    timeoutMs,
    skipUnauthorizedHandler,
    ...restInit
  } = init ?? {}

  const callerHeaders = normalizeHeaders(initHeaders)
  const hasCallerAuth = Object.keys(callerHeaders).some(
    (key) => key.toLowerCase() === 'authorization',
  )
  const authToken = hasCallerAuth ? null : (authTokenProvider?.() ?? null)

  const controller = new AbortController()
  let timedOut = false
  let timeoutId: ReturnType<typeof setTimeout> | undefined

  const onExternalAbort = (): void => {
    controller.abort(externalSignal?.reason)
  }

  if (externalSignal) {
    if (externalSignal.aborted) {
      throw createAbortError()
    }
    externalSignal.addEventListener('abort', onExternalAbort, { once: true })
  }

  if (timeoutMs !== undefined && Number.isFinite(timeoutMs) && timeoutMs > 0) {
    timeoutId = setTimeout(() => {
      timedOut = true
      controller.abort()
    }, timeoutMs)
  }

  let response: Response
  try {
    response = await fetch(`/api${normalizedPath}`, {
      ...restInit,
      signal: controller.signal,
      headers: {
        Accept: 'application/json',
        ...(restInit.body !== undefined && restInit.body !== null
          ? { 'Content-Type': 'application/json' }
          : {}),
        ...(authToken ? { Authorization: `Basic ${authToken}` } : {}),
        ...callerHeaders,
      },
    })
  } catch (err) {
    if (timedOut) {
      throw new ApiError<TExtra>('La solicitud tardó demasiado. Intenta nuevamente.', 0)
    }
    if (isAbortError(err)) {
      throw err
    }
    if (err instanceof TypeError) {
      throw new ApiError<TExtra>(
        'No fue posible conectar con el servidor. Verifica tu conexión.',
        0,
      )
    }
    throw err
  } finally {
    if (timeoutId !== undefined) {
      clearTimeout(timeoutId)
    }
    if (externalSignal) {
      externalSignal.removeEventListener('abort', onExternalAbort)
    }
  }

  if (response.status === 204 || response.status === 205) {
    return undefined as T
  }

  const contentType = response.headers.get('content-type') ?? ''
  const isJson =
    contentType.includes('application/json') || contentType.includes('application/problem+json')

  let payload: unknown = undefined
  if (isJson) {
    const rawText = await response.text()
    if (rawText.trim().length > 0) {
      try {
        payload = JSON.parse(rawText) as unknown
      } catch {
        payload = undefined
      }
    }
  }

  if (!response.ok) {
    const problem = (payload ?? undefined) as (ProblemDetail<TExtra> & Partial<TExtra>) | undefined
    if (response.status === 401) {
      if (!skipUnauthorizedHandler) {
        unauthorizedHandler?.()
      }
      throw new ApiError<TExtra>(UNAUTHORIZED_MESSAGE, 401, problem)
    }
    const message = problem?.detail || problem?.title || `Error HTTP ${response.status}`
    throw new ApiError<TExtra>(message, response.status, problem)
  }

  return payload as T
}
