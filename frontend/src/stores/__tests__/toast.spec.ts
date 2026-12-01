import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { useToastStore } from '../toast'

describe('useToastStore', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.useFakeTimers()
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('queues success, error, and info toasts and auto-dismisses after 4000ms', () => {
    const store = useToastStore()

    const id1 = store.success('Compra registrada')
    const id2 = store.error('No fue posible completar')
    const id3 = store.info('Actualización completada')

    expect(store.toasts).toHaveLength(3)
    expect(store.toasts[0]).toEqual({ id: id1, type: 'success', message: 'Compra registrada' })
    expect(store.toasts[1]).toEqual({ id: id2, type: 'error', message: 'No fue posible completar' })
    expect(store.toasts[2]).toEqual({ id: id3, type: 'info', message: 'Actualización completada' })

    vi.advanceTimersByTime(3999)
    expect(store.toasts).toHaveLength(3)

    vi.advanceTimersByTime(1)
    expect(store.toasts).toHaveLength(0)
  })

  it('allows manual dismiss and clearing all active toasts', () => {
    const store = useToastStore()

    const id1 = store.success('Uno')
    store.info('Dos')
    expect(store.toasts).toHaveLength(2)

    store.dismiss(id1)
    expect(store.toasts).toHaveLength(1)
    expect(store.toasts[0]?.message).toBe('Dos')

    store.clear()
    expect(store.toasts).toHaveLength(0)
  })
})
