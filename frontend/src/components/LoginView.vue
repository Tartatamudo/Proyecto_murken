<script setup lang="ts">
import { ref } from 'vue'
import { Beer, Lock, User } from 'lucide-vue-next'
import { useAuthStore } from '@/stores/auth'

const emit = defineEmits<{
  authenticated: []
}>()

const authStore = useAuthStore()
const username = ref('')
const password = ref('')
const localError = ref<string | null>(null)

async function handleSubmit(): Promise<void> {
  localError.value = null
  const user = username.value.trim()
  if (!user || !password.value) {
    localError.value = 'Ingresa tu usuario y contraseña.'
    return
  }
  const ok = await authStore.login(user, password.value)
  if (ok) {
    password.value = ''
    emit('authenticated')
  }
}
</script>

<template>
  <div class="flex min-h-screen w-full items-center justify-center bg-[#0F1C26] px-4 py-8 text-white">
    <div class="w-full max-w-md rounded-2xl border border-white/10 bg-white/5 p-7 shadow-2xl backdrop-blur-md sm:p-9">
      <div class="flex flex-col items-center gap-3 text-center">
        <div class="flex h-12 w-12 items-center justify-center rounded-xl border border-amber-400/30 bg-amber-500/15 text-amber-400">
          <Beer :size="24" :stroke-width="1.8" aria-hidden="true" />
        </div>
        <div>
          <p class="text-2xl font-extrabold tracking-tight text-white">
            MURKEN<span class="text-amber-400">.</span>
          </p>
          <p class="text-[11px] font-bold uppercase tracking-[0.2em] text-amber-400">
            ERP Cervecero
          </p>
        </div>
      </div>

      <form class="mt-7 space-y-4" @submit.prevent="handleSubmit">
        <div>
          <label for="login-username" class="block text-xs font-semibold text-slate-300">
            Usuario
          </label>
          <div class="relative mt-1.5">
            <User
              :size="16"
              :stroke-width="1.75"
              class="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-slate-400"
              aria-hidden="true"
            />
            <input
              id="login-username"
              v-model="username"
              data-testid="login-username"
              type="text"
              autocomplete="username"
              placeholder="admin"
              class="w-full rounded-xl border border-white/15 bg-white/10 py-2.5 pl-10 pr-3 text-sm text-white placeholder:text-slate-400 focus:border-amber-400 focus:outline-none focus:ring-2 focus:ring-amber-400/25"
            />
          </div>
        </div>

        <div>
          <label for="login-password" class="block text-xs font-semibold text-slate-300">
            Contraseña
          </label>
          <div class="relative mt-1.5">
            <Lock
              :size="16"
              :stroke-width="1.75"
              class="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-slate-400"
              aria-hidden="true"
            />
            <input
              id="login-password"
              v-model="password"
              data-testid="login-password"
              type="password"
              autocomplete="current-password"
              placeholder="••••••••"
              class="w-full rounded-xl border border-white/15 bg-white/10 py-2.5 pl-10 pr-3 text-sm text-white placeholder:text-slate-400 focus:border-amber-400 focus:outline-none focus:ring-2 focus:ring-amber-400/25"
            />
          </div>
        </div>

        <p
          v-if="localError || authStore.error"
          data-testid="login-error"
          role="alert"
          class="rounded-xl border border-red-400/30 bg-red-500/15 px-3.5 py-2.5 text-xs font-medium text-red-200"
        >
          {{ localError || authStore.error }}
        </p>

        <button
          type="submit"
          data-testid="login-submit"
          :disabled="authStore.loading"
          class="w-full rounded-xl bg-amber-500 py-3 text-sm font-bold text-white shadow-lg shadow-amber-500/20 transition hover:bg-amber-600 disabled:cursor-not-allowed disabled:opacity-60"
        >
          {{ authStore.loading ? 'Ingresando...' : 'Ingresar al ERP' }}
        </button>
      </form>
    </div>
  </div>
</template>
