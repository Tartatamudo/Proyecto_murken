export interface ProblemDetail {
  title?: string
  status?: number
  detail?: string
  errors?: Record<string, string>
}

export class ApiError extends Error {
  readonly status: number
  readonly problem?: ProblemDetail

  constructor(message: string, status: number, problem?: ProblemDetail) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.problem = problem
  }
}

export async function apiRequest<T>(path: string, init?: RequestInit): Promise<T> {
  const normalizedPath = path.startsWith('/') ? path : `/${path}`
  const response = await fetch(`/api${normalizedPath}`, {
    credentials: 'same-origin',
    headers: {
      Accept: 'application/json',
      ...(init?.body ? { 'Content-Type': 'application/json' } : {}),
      ...init?.headers,
    },
    ...init,
  })

  const contentType = response.headers.get('content-type') ?? ''
  const isJson = contentType.includes('application/json') || contentType.includes('application/problem+json')
  const payload = isJson ? ((await response.json()) as unknown) : undefined

  if (!response.ok) {
    const problem = (payload ?? undefined) as ProblemDetail | undefined
    const message = problem?.detail || problem?.title || `Error HTTP ${response.status}`
    throw new ApiError(message, response.status, problem)
  }

  return payload as T
}
