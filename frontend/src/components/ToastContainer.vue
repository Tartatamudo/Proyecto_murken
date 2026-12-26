<script setup lang="ts">
import { AlertCircle, CheckCircle2, Info, X } from 'lucide-vue-next'
import { useToastStore, type ToastType } from '@/stores/toast'

const toastStore = useToastStore()

const STYLE_MAP: Record<ToastType, string> = {
  success: 'border-emerald-200 bg-emerald-50 text-emerald-900',
  error: 'border-red-200 bg-red-50 text-red-900',
  info: 'border-stone-200 bg-white text-stone-900',
}

const ICON_MAP = {
  success: CheckCircle2,
  error: AlertCircle,
  info: Info,
}
</script>

<template>
  <div
    data-testid="toast-container"
    aria-live="polite"
    class="pointer-events-none fixed right-4 bottom-4 left-4 z-50 flex flex-col gap-2 sm:left-auto sm:w-full sm:max-w-sm"
  >
    <div
      v-for="toast in toastStore.toasts"
      :key="toast.id"
      :data-testid="`toast-${toast.type}`"
      :role="toast.type === 'error' ? 'alert' : 'status'"
      class="pointer-events-auto flex items-start justify-between gap-3 rounded-xl border px-4 py-3 text-sm shadow-md transition"
      :class="STYLE_MAP[toast.type]"
    >
      <div class="flex items-start gap-2.5">
        <component
          :is="ICON_MAP[toast.type]"
          :size="18"
          :stroke-width="1.75"
          class="mt-0.5 shrink-0"
          aria-hidden="true"
        />
        <p class="leading-snug font-medium">{{ toast.message }}</p>
      </div>
      <button
        type="button"
        :data-testid="`toast-dismiss-${toast.id}`"
        aria-label="Cerrar notificación"
        class="shrink-0 rounded p-0.5 opacity-70 transition hover:opacity-100"
        @click="toastStore.dismiss(toast.id)"
      >
        <X :size="16" :stroke-width="1.75" aria-hidden="true" />
      </button>
    </div>
  </div>
</template>
