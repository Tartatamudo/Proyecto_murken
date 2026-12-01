import { defineStore } from 'pinia'
import { ref } from 'vue'

export type ToastType = 'success' | 'error' | 'info'

export interface ToastItem {
  id: number
  type: ToastType
  message: string
}

export const useToastStore = defineStore('toast', () => {
  const toasts = ref<ToastItem[]>([])
  let nextId = 1
  const timers = new Map<number, ReturnType<typeof setTimeout>>()

  function addToast(type: ToastType, message: string, durationMs = 4000): number {
    const id = nextId++
    toasts.value = [...toasts.value, { id, type, message }]

    if (durationMs > 0) {
      const timer = setTimeout(() => {
        dismiss(id)
      }, durationMs)
      timers.set(id, timer)
    }

    return id
  }

  function success(message: string, durationMs = 4000): number {
    return addToast('success', message, durationMs)
  }

  function error(message: string, durationMs = 4000): number {
    return addToast('error', message, durationMs)
  }

  function info(message: string, durationMs = 4000): number {
    return addToast('info', message, durationMs)
  }

  function dismiss(id: number): void {
    const timer = timers.get(id)
    if (timer !== undefined) {
      clearTimeout(timer)
      timers.delete(id)
    }
    toasts.value = toasts.value.filter((toast) => toast.id !== id)
  }

  function clear(): void {
    for (const timer of timers.values()) {
      clearTimeout(timer)
    }
    timers.clear()
    toasts.value = []
  }

  return {
    toasts,
    success,
    error,
    info,
    dismiss,
    clear,
  }
})
