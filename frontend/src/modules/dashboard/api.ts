import { apiRequest } from '@/api/client'
import type { DashboardResumen } from './types'

export function getDashboard(limiteOperaciones = 10): Promise<DashboardResumen> {
  const params = new URLSearchParams()
  params.set('limiteOperaciones', String(limiteOperaciones))
  return apiRequest<DashboardResumen>(`/dashboard?${params.toString()}`)
}
