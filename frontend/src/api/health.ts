import { apiRequest } from './client'

export interface HealthStatus {
  status: string
  service: string
  database: string
  version: string
  timestamp: string
}

export function fetchHealth(): Promise<HealthStatus> {
  return apiRequest<HealthStatus>('/health')
}
