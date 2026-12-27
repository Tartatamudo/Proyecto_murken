import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { UNAUTHORIZED_MESSAGE, useAuthStore } from '@/stores/auth'
import LoginGate from '../LoginGate.vue'

describe('LoginGate', () => {
  beforeEach(() => {
    sessionStorage.clear()
    setActivePinia(createPinia())
    vi.restoreAllMocks()
  })

  afterEach(() => {
    sessionStorage.clear()
  })

  it('renders accessible login form and focuses username input on mount', async () => {
    const wrapper = mount(LoginGate, {
      attachTo: document.body,
      global: {
        plugins: [createPinia()],
      },
    })
    await flushPromises()

    try {
      const usernameLabel = wrapper.get('label[for="auth-username"]')
      const passwordLabel = wrapper.get('label[for="auth-password"]')
      const usernameInput = wrapper.get('#auth-username')
      const passwordInput = wrapper.get('#auth-password')

      expect(usernameLabel.text()).toContain('Usuario')
      expect(passwordLabel.text()).toContain('Contraseña')
      expect(usernameInput.attributes('autocomplete')).toBe('username')
      expect(passwordInput.attributes('autocomplete')).toBe('current-password')
      expect(document.activeElement).toBe(usernameInput.element)
    } finally {
      wrapper.unmount()
    }
  })

  it('authenticates user on valid form submit and clears password in memory', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      new Response(JSON.stringify({ totalActivas: 0 }), {
        status: 200,
        headers: { 'content-type': 'application/json' },
      }),
    )

    const pinia = createPinia()
    setActivePinia(pinia)
    const authStore = useAuthStore(pinia)

    const wrapper = mount(LoginGate, {
      global: {
        plugins: [pinia],
      },
    })

    await wrapper.get('#auth-username').setValue('operador')
    await wrapper.get('#auth-password').setValue('secreto')
    await wrapper.get('form').trigger('submit')
    await flushPromises()

    expect(authStore.isAuthenticated).toBe(true)
    expect(authStore.username).toBe('operador')
    expect((wrapper.get('#auth-password').element as HTMLInputElement).value).toBe('')
  })

  it('shows role="alert" error message when credentials are rejected (401)', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      new Response(JSON.stringify({ status: 401 }), {
        status: 401,
        headers: { 'content-type': 'application/problem+json' },
      }),
    )

    const wrapper = mount(LoginGate, {
      global: {
        plugins: [createPinia()],
      },
    })

    await wrapper.get('#auth-username').setValue('operador')
    await wrapper.get('#auth-password').setValue('incorrecta')
    await wrapper.get('form').trigger('submit')
    await flushPromises()

    const alert = wrapper.get('[role="alert"]')
    expect(alert.text()).toBe(UNAUTHORIZED_MESSAGE)
  })

  it('prevents double submit while login request is pending', async () => {
    let resolveFetch: ((response: Response) => void) | undefined
    const fetchSpy = vi.spyOn(globalThis, 'fetch').mockImplementation(
      () =>
        new Promise<Response>((resolve) => {
          resolveFetch = resolve
        }),
    )

    const wrapper = mount(LoginGate, {
      global: {
        plugins: [createPinia()],
      },
    })

    await wrapper.get('#auth-username').setValue('operador')
    await wrapper.get('#auth-password').setValue('secreto')

    await wrapper.get('form').trigger('submit')
    await wrapper.get('form').trigger('submit')

    expect(fetchSpy).toHaveBeenCalledTimes(1)
    expect(wrapper.get('[data-testid="login-submit"]').attributes('disabled')).toBeDefined()

    resolveFetch?.(
      new Response(JSON.stringify({ totalActivas: 0 }), {
        status: 200,
        headers: { 'content-type': 'application/json' },
      }),
    )
    await flushPromises()
  })
})
