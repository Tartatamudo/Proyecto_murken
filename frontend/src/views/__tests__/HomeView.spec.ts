import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import HomeView from '../HomeView.vue'
import * as healthApi from '@/api/health'

describe('HomeView', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.restoreAllMocks()
  })

  it('displays backend and database UP status on mount', async () => {
    vi.spyOn(healthApi, 'fetchHealth').mockResolvedValue({
      status: 'UP',
      service: 'murken-erp-backend',
      database: 'UP',
      version: '0.0.1-SNAPSHOT',
      timestamp: '2026-11-29T00:00:00Z',
    })

    const wrapper = mount(HomeView, {
      global: {
        plugins: [createPinia()],
      },
    })

    await flushPromises()

    expect(wrapper.get('[data-testid="backend-status"]').text()).toBe('UP')
    expect(wrapper.get('[data-testid="database-status"]').text()).toBe('UP')
    expect(wrapper.text()).toContain('Módulos del alcance (11)')
    expect(wrapper.text()).toContain('Barriles')
  })
})
