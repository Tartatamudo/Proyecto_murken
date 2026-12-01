import type { AlertaStock } from '@/modules/alertas/types'
import type { KardexMovimiento } from '@/modules/kardex/types'
import type { StockGlobal } from '@/modules/stock/types'

export type { AlertaStock, KardexMovimiento, StockGlobal }

export const LIMITES_OPERACIONES = [5, 10, 20, 50] as const

export type LimiteOperaciones = (typeof LIMITES_OPERACIONES)[number]

export interface DashboardResumen {
  totalAlertasActivas: number
  alertasActivas: AlertaStock[]
  saldos: StockGlobal
  operacionesRecientes: KardexMovimiento[]
}
