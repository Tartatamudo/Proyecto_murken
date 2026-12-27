<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useAuthStore } from '@/stores/auth'

const authStore = useAuthStore()

const username = ref('')
const password = ref('')
const usernameInputRef = ref<HTMLInputElement | null>(null)

onMounted(() => {
  usernameInputRef.value?.focus()
})

async function handleSubmit(): Promise<void> {
  if (authStore.submitting) {
    return
  }
  const ok = await authStore.login(username.value, password.value)
  if (ok) {
    password.value = ''
  }
}
</script>

<template>
  <div class="flex min-h-screen items-center justify-center bg-stone-50 px-4 py-12">
    <section
      aria-labelledby="login-gate-title"
      class="w-full max-w-sm rounded-xl border border-stone-200 bg-white p-6 shadow-sm sm:p-8"
    >
      <div class="mb-6 flex flex-col items-center text-center">
        <span
          class="mb-3 flex h-11 w-11 items-center justify-center rounded-xl bg-amber-600 text-lg font-bold text-white"
          aria-hidden="true"
        >
          M
        </span>
        <h1
          id="login-gate-title"
          class="text-lg font-semibold tracking-tight text-stone-900"
        >
          Murken
        </h1>
        <p class="mt-1 text-sm text-stone-500">
          Inicia sesión para continuar
        </p>
      </div>

      <form class="space-y-4" novalidate @submit.prevent="handleSubmit">
        <div
          v-if="authStore.authError"
          role="alert"
          data-testid="login-error"
          class="rounded-lg border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-700"
        >
          {{ authStore.authError }}
        </div>

        <div>
          <label
            for="auth-username"
            class="mb-1.5 block text-sm font-medium text-stone-700"
          >
            Usuario
          </label>
          <input
            id="auth-username"
            ref="usernameInputRef"
            v-model="username"
            type="text"
            name="username"
            autocomplete="username"
            required
            :disabled="authStore.submitting"
            class="block w-full rounded-lg border border-stone-300 bg-white px-3 py-2 text-sm text-stone-900 shadow-xs outline-none transition placeholder:text-stone-400 focus:border-amber-500 focus:ring-2 focus:ring-amber-500/20 disabled:bg-stone-100 disabled:text-stone-500"
            placeholder="Ingresa tu usuario"
          />
        </div>

        <div>
          <label
            for="auth-password"
            class="mb-1.5 block text-sm font-medium text-stone-700"
          >
            Contraseña
          </label>
          <input
            id="auth-password"
            v-model="password"
            type="password"
            name="password"
            autocomplete="current-password"
            required
            :disabled="authStore.submitting"
            class="block w-full rounded-lg border border-stone-300 bg-white px-3 py-2 text-sm text-stone-900 shadow-xs outline-none transition placeholder:text-stone-400 focus:border-amber-500 focus:ring-2 focus:ring-amber-500/20 disabled:bg-stone-100 disabled:text-stone-500"
            placeholder="Ingresa tu contraseña"
          />
        </div>

        <button
          type="submit"
          data-testid="login-submit"
          :disabled="authStore.submitting"
          class="inline-flex w-full items-center justify-center rounded-lg bg-amber-600 px-4 py-2.5 text-sm font-semibold text-white transition hover:bg-amber-700 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-amber-600 disabled:cursor-not-allowed disabled:opacity-60"
        >
          {{ authStore.submitting ? 'Ingresando...' : 'Ingresar' }}
        </button>
      </form>
    </section>
  </div>
</template>
