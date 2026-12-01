import { apiRequest } from '@/api/client'
import type { AlertaResumen, AlertaStock, FiltroEstadoAlerta } from './types'

export function listAlertas(estado: FiltroEstadoAlerta = 'ACTIVA'): Promise<AlertaStock[]> {
  return apiRequest<AlertaStock[]>(`/alertas?estado=${encodeURIComponent(estado)}`)
}

export function fetchAlertasResumen(): Promise<AlertaResumen> {
  return apiRequest<AlertaResumen>('/alertas/resumen')
}
