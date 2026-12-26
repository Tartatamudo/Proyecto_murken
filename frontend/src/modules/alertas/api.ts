import { apiRequest } from '@/api/client'
import type { AlertaResumen, AlertaStock, FiltroEstadoAlerta } from './types'

export function listAlertas(estado: FiltroEstadoAlerta = 'ACTIVA'): Promise<AlertaStock[]> {
  const params = new URLSearchParams()
  params.set('estado', estado)
  return apiRequest<AlertaStock[]>(`/alertas?${params.toString()}`)
}

export function fetchAlertasResumen(): Promise<AlertaResumen> {
  return apiRequest<AlertaResumen>('/alertas/resumen')
}
