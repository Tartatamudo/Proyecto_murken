import { describe, expect, it } from 'vitest'
import {
  formatCantidad,
  formatEstadoOperacion,
  formatFechaHora,
  formatItemTipoKardex,
  formatMoneda,
  formatOrigenKardex,
  formatTipoMovimiento,
} from '../formatters'

describe('formatters', () => {
  it('formats quantities in es-CL adaptive decimals without trailing zeros', () => {
    expect(formatCantidad(40.0)).toBe('40')
    expect(formatCantidad('40.000')).toBe('40')
    expect(formatCantidad(2.5)).toBe('2,5')
    expect(formatCantidad(0.125)).toBe('0,125')
    expect(formatCantidad(1500)).toBe('1.500')
    expect(formatCantidad(1234.5678, 2)).toBe('1.234,57')
    expect(formatCantidad(-0)).toBe('0')
    expect(formatCantidad(null)).toBe('0')
    expect(formatCantidad(undefined)).toBe('0')
    expect(formatCantidad('')).toBe('0')
    expect(formatCantidad('abc')).toBe('0')
    expect(formatCantidad(Number.NaN)).toBe('0')
  })

  it('formats currency deterministically in CLP es-CL', () => {
    expect(formatMoneda(30000)).toBe('$30.000')
    expect(formatMoneda('30612.75')).toBe('$30.612,75')
    expect(formatMoneda(1500.5)).toBe('$1.500,50')
    expect(formatMoneda(0)).toBe('$0')
    expect(formatMoneda(-1500)).toBe('-$1.500')
    expect(formatMoneda(null)).toBe('$0')
    expect(formatMoneda(undefined)).toBe('$0')
    expect(formatMoneda('')).toBe('$0')
    expect(formatMoneda('invalid')).toBe('$0')
  })

  it('maps Kardex origenTipo and itemTipo to readable labels', () => {
    expect(formatOrigenKardex('COMPRA')).toBe('Compra')
    expect(formatOrigenKardex('ANULACION_COMPRA')).toBe('Anulación compra')
    expect(formatOrigenKardex('VENTA')).toBe('Venta')
    expect(formatOrigenKardex('ANULACION_VENTA')).toBe('Anulación venta')
    expect(formatOrigenKardex('PRODUCCION')).toBe('Producción')
    expect(formatOrigenKardex('EMBARRILADO')).toBe('Embarrilado')
    expect(formatOrigenKardex('ANULACION_EMBARRILADO')).toBe('Anulación embarrilado')
    expect(formatOrigenKardex('OTRO')).toBe('OTRO')

    expect(formatItemTipoKardex('INSUMO')).toBe('Insumo')
    expect(formatItemTipoKardex('CERVEZA')).toBe('Cerveza')
    expect(formatItemTipoKardex('BARRIL')).toBe('Barril')
    expect(formatItemTipoKardex('DESCONOCIDO')).toBe('DESCONOCIDO')
  })

  it('formats ISO timestamps safely with fallback', () => {
    expect(formatFechaHora(null)).toBe('—')
    expect(formatFechaHora(undefined)).toBe('—')
    expect(formatFechaHora('')).toBe('—')
    expect(formatFechaHora('fecha-invalida')).toBe('fecha-invalida')

    const formatted = formatFechaHora('2026-11-29T14:30:00Z')
    expect(formatted).not.toBe('—')
    expect(formatted.length).toBeGreaterThan(4)
  })

  it('maps movement types and operation states to readable labels', () => {
    expect(formatTipoMovimiento('ENTRADA')).toBe('Entrada')
    expect(formatTipoMovimiento('SALIDA')).toBe('Salida')
    expect(formatTipoMovimiento('OTRO')).toBe('OTRO')
    expect(formatTipoMovimiento('')).toBe('—')

    expect(formatEstadoOperacion('ACTIVA')).toBe('Activa')
    expect(formatEstadoOperacion('ANULADA')).toBe('Anulada')
    expect(formatEstadoOperacion('ACTIVO')).toBe('Activo')
    expect(formatEstadoOperacion('ANULADO')).toBe('Anulado')
    expect(formatEstadoOperacion('RESUELTA')).toBe('Resuelta')
    expect(formatEstadoOperacion('DESCONOCIDO')).toBe('DESCONOCIDO')
    expect(formatEstadoOperacion('')).toBe('—')
  })
})
