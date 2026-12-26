import { describe, expect, it } from 'vitest'
import { toLocalDateKey } from '../dateChile'

describe('toLocalDateKey (America/Santiago)', () => {
  it('maps late-night Chile timestamp in next UTC day back to Chile local date', () => {
    // 2026-12-26T22:30:00-03:00 === 2026-12-27T01:30:00Z
    expect(toLocalDateKey('2026-12-27T01:30:00Z')).toBe('2026-12-26')
  })

  it('maps midday UTC timestamp to same Chile date', () => {
    expect(toLocalDateKey('2026-12-26T15:00:00Z')).toBe('2026-12-26')
  })

  it('returns trimmed input when timestamp is invalid', () => {
    expect(toLocalDateKey('not-a-date')).toBe('not-a-date')
  })
})
