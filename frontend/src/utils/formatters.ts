const ORIGEN_KARDEX_LABELS: Record<string, string> = {
  COMPRA: 'Compra',
  ANULACION_COMPRA: 'Anulación compra',
  VENTA: 'Venta',
  ANULACION_VENTA: 'Anulación venta',
  PRODUCCION: 'Producción',
  EMBARRILADO: 'Embarrilado',
  ANULACION_EMBARRILADO: 'Anulación embarrilado',
}

const ITEM_TIPO_KARDEX_LABELS: Record<string, string> = {
  INSUMO: 'Insumo',
  CERVEZA: 'Cerveza',
  BARRIL: 'Barril',
}

const TIPO_MOVIMIENTO_LABELS: Record<string, string> = {
  ENTRADA: 'Entrada',
  SALIDA: 'Salida',
}

const ESTADO_OPERACION_LABELS: Record<string, string> = {
  ACTIVA: 'Activa',
  ANULADA: 'Anulada',
  ACTIVO: 'Activo',
  ANULADO: 'Anulado',
  RESUELTA: 'Resuelta',
}

const dateTimeFormatter = new Intl.DateTimeFormat('es-CL', {
  dateStyle: 'short',
  timeStyle: 'short',
})

function parseNumeric(value: number | string | null | undefined): number | null {
  if (value === null || value === undefined) {
    return null
  }
  if (typeof value === 'string' && value.trim() === '') {
    return null
  }
  const numeric = Number(value)
  if (!Number.isFinite(numeric)) {
    return null
  }
  return Object.is(numeric, -0) || numeric === 0 ? 0 : numeric
}

export function formatCantidad(
  value: number | string | null | undefined,
  maxDecimals = 3,
): string {
  const numeric = parseNumeric(value)
  if (numeric === null) {
    return '0'
  }
  return new Intl.NumberFormat('es-CL', {
    minimumFractionDigits: 0,
    maximumFractionDigits: maxDecimals,
  }).format(numeric)
}

export function formatMoneda(value: number | string | null | undefined): string {
  const numeric = parseNumeric(value)
  if (numeric === null) {
    return '$0'
  }
  const sign = numeric < 0 ? '-' : ''
  const absRounded = Math.round((Math.abs(numeric) + Number.EPSILON) * 100) / 100
  const totalCents = Math.round(absRounded * 100)
  const intPart = Math.floor(totalCents / 100)
  const cents = totalCents % 100
  const formattedInt = String(intPart).replace(/\B(?=(\d{3})+(?!\d))/g, '.')
  if (cents === 0) {
    return `${sign}$${formattedInt}`
  }
  return `${sign}$${formattedInt},${String(cents).padStart(2, '0')}`
}

export function formatOrigenKardex(origenTipo: string): string {
  return ORIGEN_KARDEX_LABELS[origenTipo] ?? (origenTipo || '—')
}

export function formatItemTipoKardex(itemTipo: string): string {
  return ITEM_TIPO_KARDEX_LABELS[itemTipo] ?? (itemTipo || '—')
}

export function formatTipoMovimiento(tipo: string): string {
  return TIPO_MOVIMIENTO_LABELS[tipo] ?? (tipo || '—')
}

export function formatEstadoOperacion(estado: string): string {
  return ESTADO_OPERACION_LABELS[estado] ?? (estado || '—')
}

export function formatFechaHora(iso: string | null | undefined): string {
  if (!iso) {
    return '—'
  }
  const date = new Date(iso)
  if (Number.isNaN(date.getTime())) {
    return iso
  }
  return dateTimeFormatter.format(date)
}
